package com.yichede.yichederrpg.dungeon;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.*;

/** Shared server-thread terrain budget across all encounter sites and world-boss arenas.
 * Never joins a chunk future; idle/abandoned instances do not keep chunks forced. */
public final class BudgetedTerrainWork {
    public static final int EDITS_PER_TICK = 768;
    public static final int SLICE = 128;
    public static final int MAX_CHUNK_REQUESTS = 2;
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
    public static void tick(MinecraftServer server) {
        if (runtimeServer != server) { runtimeServer = server; lastTick = Long.MIN_VALUE; }
        long tick = server.getTickCount();
        if (lastTick == tick) return;
        lastTick = tick;
        IN_FLIGHT.removeIf(CompletableFuture::isDone);
        TerrainTickBudget budget = new TerrainTickBudget();
        int turns = JOBS.size();
        while (budget.hasSlice() && turns-- > 0 && !JOBS.isEmpty()) {
            Job job = JOBS.removeFirst();
            if (!job.valid.getAsBoolean()) { job.release(); continue; }
            if (!job.active.getAsBoolean()) { job.release(); JOBS.addLast(job); continue; }
            if (++job.activeTicks > 20 * 120) { job.release(); job.failed.run(); continue; }
            boolean loaded = true, broken = false;
            for (ChunkPos chunk : job.chunks) {
                if (job.held.contains(chunk)) job.level.getChunkSource().addTicketWithRadius(
                        com.yichede.yichederrpg.registry.ModTerrainTickets.ENCOUNTER_TERRAIN.get(), chunk, 0);
                if (job.level.hasChunk(chunk.x(), chunk.z())) continue;
                loaded = false;
                CompletableFuture<?> prior = job.loading.get(chunk.pack());
                if (prior != null && prior.isCompletedExceptionally()) { broken = true; break; }
                if ((prior == null || prior.isDone()) && IN_FLIGHT.size() < MAX_CHUNK_REQUESTS && budget.requestChunk()) {
                    job.level.getChunkSource().addTicketWithRadius(
                            com.yichede.yichederrpg.registry.ModTerrainTickets.ENCOUNTER_TERRAIN.get(), chunk, 0);
                    job.held.add(chunk);
                    var future = job.level.getChunkSource().getChunkFuture(chunk.x(), chunk.z(), ChunkStatus.FULL, true);
                    job.loading.put(chunk.pack(), future); IN_FLIGHT.add(future);
                }
            }
            if (broken) { job.release(); job.failed.run(); continue; }
            if (!loaded) { JOBS.addLast(job); continue; }
            if (job.edits == null) {
                job.edits = job.plan.get();
                // Fail closed if a plan unexpectedly exceeds its preloaded footprint.
                if (job.edits.stream().anyMatch(edit -> !job.chunkKeys.contains(ChunkPos.pack(edit.pos())))) {
                    job.release(); job.failed.run(); continue;
                }
            }
            int taken = Math.min(SLICE, job.edits.size() - job.index);
            for (int i = 0; i < taken; i++) {
                var edit = job.edits.get(job.index++);
                if (!job.level.getBlockState(edit.pos()).equals(edit.state()))
                    job.level.setBlock(edit.pos(), edit.state(), edit.flags());
            }
            budget.consumeSlice(); // Includes bounded objective sockets (< 64 blocks) on a separate terminal turn.
            if (taken == 0) { job.release(); job.complete.run(); }
            else JOBS.addLast(job);
        }
    }
    private static final class Job {
        final UUID scope; final ServerLevel level; final List<ChunkPos> chunks; final Set<Long> chunkKeys;
        final Supplier<List<AncientCaveArenaLayout.Placement>> plan;
        final BooleanSupplier valid, active; final Runnable complete, failed;
        final Map<Long, CompletableFuture<?>> loading = new HashMap<>();
        final Set<ChunkPos> held = new HashSet<>();
        List<AncientCaveArenaLayout.Placement> edits;
        int index, activeTicks;
        void release() {
            // Tickets have one owner per location within this queue; overlapping jobs retain their lease.
            for (ChunkPos chunk : held) if (JOBS.stream().noneMatch(other -> other != this
                    && other.level == level && other.held.contains(chunk)))
                level.getChunkSource().removeTicketWithRadius(
                        com.yichede.yichederrpg.registry.ModTerrainTickets.ENCOUNTER_TERRAIN.get(), chunk, 0);
            held.clear();
        }
        Job(UUID scope, ServerLevel level, List<ChunkPos> chunks, Supplier<List<AncientCaveArenaLayout.Placement>> plan,
                BooleanSupplier valid, BooleanSupplier active, Runnable complete, Runnable failed) {
            this.scope = scope; this.level = level; this.chunks = List.copyOf(chunks);
            this.chunkKeys = chunks.stream().map(ChunkPos::pack).collect(java.util.stream.Collectors.toSet());
            this.plan = plan; this.valid = valid; this.active = active; this.complete = complete; this.failed = failed;
        }
    }
}
