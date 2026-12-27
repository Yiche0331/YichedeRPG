package com.yichede.yichederrpg.dungeon;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import com.yichede.yichederrpg.registry.ModTerrainTickets;
import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;

/** Shared server-thread terrain budget across all encounter sites and world-boss arenas.
 * Never joins a chunk future; idle/abandoned instances do not keep chunks forced. */
public final class BudgetedTerrainWork {
    public static final int EDITS_PER_TICK = 768;
    public static final int SLICE = 128;
    public static final int MAX_CHUNK_REQUESTS = 2;
    private record Lease(ServerLevel level, ChunkPos chunk) {}
    private static final TerrainLeases<Lease> LEASES = new TerrainLeases<>();
    private static final Deque<Job> JOBS = new ArrayDeque<>();
    private static final Set<CompletableFuture<?>> IN_FLIGHT = new HashSet<>();
    private static long lastTick = Long.MIN_VALUE;
    private static MinecraftServer runtimeServer;
    private BudgetedTerrainWork() {}

    public static void clear() { JOBS.forEach(Job::release); JOBS.clear(); IN_FLIGHT.clear(); lastTick = Long.MIN_VALUE; runtimeServer = null; }
    public static void cancel(UUID scope) { JOBS.removeIf(job -> { if (!job.scope.equals(scope)) return false; job.release(); return true; }); }
    public static List<ChunkPos> chunks(int x, int z, int radius) {
        List<ChunkPos> result = new ArrayList<>();
        for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++)
            for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) result.add(new ChunkPos(cx, cz));
        return result;
    }
    public static void submit(UUID scope, ServerLevel level, List<ChunkPos> chunks,
            Supplier<List<AncientCaveArenaLayout.Placement>> plan, BooleanSupplier valid,
            BooleanSupplier active, Runnable complete, Runnable failed) {
        JOBS.addLast(new Job(scope, level, chunks, plan, valid, active, complete, failed));
    }
    static boolean hasWork() {
        // An inactive job remains resumable, but must not reserve a slice on every tick.
        for (Job job : JOBS) if (!job.suspended) return true;
        return false;
    }

    static int inFlight() {
        IN_FLIGHT.removeIf(CompletableFuture::isDone);
        return IN_FLIGHT.size();
    }

    static boolean needsChunkSlot() {
        return inFlight() < MAX_CHUNK_REQUESTS && JOBS.stream().anyMatch(job -> job.waiting);
    }

    static void tick(MinecraftServer server, TerrainTickBudget budget) {
        if (runtimeServer != server) { runtimeServer = server; lastTick = Long.MIN_VALUE; }
        long tick = server.getTickCount();
        if (lastTick == tick) return;
        lastTick = tick;
        IN_FLIGHT.removeIf(CompletableFuture::isDone);
        if (JOBS.isEmpty()) return;
        // Renew independently of edit turns; even a long queue must not outlive a 40-tick lease.
        if (tick % 16 == 0) {
            for (Job job : JOBS) {
                if (job.held.isEmpty()) continue;
                if (!job.valid.getAsBoolean() || !job.active.getAsBoolean()) { job.suspended = true; job.release(); }
                else for (ChunkPos chunk : job.held) job.hold(chunk);
            }
        }
        int turns = JOBS.size();
        // If all jobs were suspended last tick, poll even on a saturated entry tick. A returning
        // player makes that job eligible for the protected slice on the very next tick.
        while (turns-- > 0 && !JOBS.isEmpty()) {
            Job job = JOBS.removeFirst();
            // Until the turn is returned to the queue, every exception must release its tickets.
            boolean retained = false;
            try {
                if (!job.valid.getAsBoolean()) continue;
                job.suspended = !job.active.getAsBoolean();
                if (job.suspended) { job.release(); JOBS.addLast(job); retained = true; continue; }
                if (!budget.hasSlice()) { JOBS.addFirst(job); retained = true; break; }
                if (++job.activeTicks > 20 * 120) { job.failed.run(); continue; }
                boolean loaded = true, broken = false;
                for (Lease key : job.footprint) {
                    ChunkPos chunk = key.chunk();
                    if (job.level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) != null) {
                        if (!job.held.contains(chunk) && LEASES.retainIfOwned(key)) job.held.add(chunk);
                        continue;
                    }
                    loaded = false;
                    CompletableFuture<?> prior = job.loading.get(chunk.pack());
                    if (prior != null && TerrainChunkBridge.failed(prior)) {
                        broken = true;
                        break;
                    }
                    if (prior != null && !prior.isDone()) continue;
                    var pending = LEASES.pending(key);
                    if (pending != null) {
                        if (job.held.add(chunk)) LEASES.acquire(key);
                        job.loading.put(chunk.pack(), pending);
                        continue;
                    }
                    if (IN_FLIGHT.size() < MAX_CHUNK_REQUESTS
                            && DungeonManager.hasPreloadCapacity(IN_FLIGHT.size()) && budget.requestChunk()) {
                        var future = job.level.getChunkSource().addTicketAndLoadWithRadius(
                                ModTerrainTickets.ENCOUNTER_TERRAIN.get(), chunk, 0);
                        if (job.held.add(chunk)) LEASES.acquire(key);
                        LEASES.track(key, future);
                        job.loading.put(chunk.pack(), future); IN_FLIGHT.add(future);
                    }
                }
                job.waiting = !loaded;
                if (broken) { job.failed.run(); continue; }
                if (!loaded) { JOBS.addLast(job); retained = true; continue; }
                if (job.edits == null) {
                    job.edits = job.plan.get();
                    // Fail closed if a plan unexpectedly exceeds its preloaded footprint.
                    if (!DungeonTemplate.coveredBy(job.edits, job.chunkKeys)) {
                        job.failed.run(); continue;
                    }
                }
                budget.consumeSlice(); // Charge before writes, including bounded terminal objective sockets.
                int taken = Math.min(SLICE, job.edits.size() - job.index);
                for (int i = 0; i < taken; i++) {
                    var edit = job.edits.get(job.index++);
                    if (!job.level.getBlockState(edit.pos()).equals(edit.state()))
                        job.level.setBlock(edit.pos(), edit.state(), edit.flags());
                }
                if (taken == 0) job.complete.run();
                else { JOBS.addLast(job); retained = true; }
            } finally {
                if (!retained) job.release();
            }
        }
    }
    private static final class Job {
        final UUID scope; final ServerLevel level; final List<Lease> footprint; final Set<Long> chunkKeys;
        final Supplier<List<AncientCaveArenaLayout.Placement>> plan;
        final BooleanSupplier valid, active; final Runnable complete, failed;
        final Map<Long, CompletableFuture<?>> loading = new HashMap<>();
        final Set<ChunkPos> held = new HashSet<>();
        List<AncientCaveArenaLayout.Placement> edits;
        int index, activeTicks;
        boolean waiting, suspended;
        void hold(ChunkPos chunk) {
            level.getChunkSource().addTicketWithRadius(
                    ModTerrainTickets.ENCOUNTER_TERRAIN.get(), chunk, 0);
        }
        void release() {
            waiting = false;
            loading.clear();
            // No queue traversal, even when cancelling a whole group of overlapping jobs.
            for (ChunkPos chunk : held) {
                var key = new Lease(level, chunk);
                if (!LEASES.release(key)) continue;
                level.getChunkSource().removeTicketWithRadius(
                        ModTerrainTickets.ENCOUNTER_TERRAIN.get(), chunk, 0);
            }
            held.clear();
        }
        Job(UUID scope, ServerLevel level, List<ChunkPos> chunks, Supplier<List<AncientCaveArenaLayout.Placement>> plan,
                BooleanSupplier valid, BooleanSupplier active, Runnable complete, Runnable failed) {
            this.scope = scope; this.level = level; this.footprint = chunks.stream().map(chunk -> new Lease(level, chunk)).toList();
            this.chunkKeys = chunks.stream().map(ChunkPos::pack).collect(java.util.stream.Collectors.toSet());
            this.plan = plan; this.valid = valid; this.active = active; this.complete = complete; this.failed = failed;
        }
    }
}
