package com.yichede.yichederrpg.machine;

import com.yichede.yichederrpg.debug.RpgPerformance;
import com.yichede.yichederrpg.blockentity.SpiritFluidPipeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import java.util.*;

/** A fresh handler per module load keeps late chunk callbacks out of future instances. */
public final class SpiritFluidPipeNetworkManager implements PipeNetworkAPI {
    private static final int TRANSFER_PER_CYCLE = 1_000;
    private final Map<ServerLevel, LevelCache> caches = new WeakHashMap<>();
    SpiritFluidPipeNetworkManager() {}

    @Override
    public void invalidate(ServerLevel level, BlockPos changed) {
        LevelCache cache = caches.get(level);
        if (cache == null) return;
        cache.invalidateAt(changed);
        for (Direction side : Direction.values()) cache.invalidateAt(changed.relative(side));
    }

    @SubscribeEvent public void chunkLoaded(ChunkEvent.Load event) { chunkChanged(event); }
    @SubscribeEvent public void chunkUnloaded(ChunkEvent.Unload event) { chunkChanged(event); }
    private void chunkChanged(ChunkEvent<?> event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        long chunk = event.getChunk().getPos().pack();
        // Chunk callbacks never inspect the world or request a chunk.
        Runnable invalidate = () -> {
            LevelCache cache = caches.get(level);
            if (cache != null) cache.invalidateChunk(chunk);
        };
        if (level.getServer().isSameThread()) invalidate.run();
        else level.getServer().execute(invalidate);
    }
    @SubscribeEvent public void levelUnloaded(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) caches.remove(level);
    }
    @SubscribeEvent public void stopped(ServerStoppedEvent event) { clear(); }
    void clear() { caches.clear(); }

    @Override
    public void tick(ServerLevel level, BlockPos pipePos) {
        try (var timing = RpgPerformance.PIPES.sample()) {
            PipeNetwork network = caches.computeIfAbsent(level, ignored -> new LevelCache()).networkAt(level, pipePos);
            if (network == null || network.lastTransferTick == level.getGameTime()) return;
            network.lastTransferTick = level.getGameTime();
            List<FluidTransferCycle.Port> ports = new ArrayList<>();
            for (Endpoint endpoint : network.endpoints) {
                if (!loaded(level, endpoint.machinePos) || !loaded(level, endpoint.pipePos)) continue;
                if (!(level.getBlockEntity(endpoint.pipePos) instanceof SpiritFluidPipeBlockEntity pipe)) continue;
                FluidSideMode mode = pipe.sideMode(endpoint.pipeSide);
                if (mode == FluidSideMode.CLOSED) continue;
                var handler = level.getCapability(Capabilities.Fluid.BLOCK, endpoint.machinePos, endpoint.machineSide);
                if (handler != null) ports.add(new FluidTransferCycle.Port(endpoint.machinePos, endpoint.pipePos, handler,
                        mode.allowsInsert(), mode.allowsExtract()));
            }
            var result = FluidTransferCycle.transfer(ports, TRANSFER_PER_CYCLE, network.sourceCursor++, network.targetCursor++,
                    network::canReach);
            if (!result.fluid().isEmpty() && network.flow.refresh(result.fluid().getFluid(), level.getGameTime())) {
                for (BlockPos position : network.pipes) {
                    if (loaded(level, position) && level.getBlockEntity(position) instanceof SpiritFluidPipeBlockEntity pipe)
                        pipe.showFlow(result.fluid(), network.flow);
                }
            }
        }
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }
    private static long chunk(BlockPos pos) { return ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4); }

    /** Rebuilds are sliced; complete cached networks keep their original transfer cadence. */
    private static final class NetworkBuild {
        final Set<BlockPos> pipes = new HashSet<>();
        final Set<Endpoint> endpoints = new HashSet<>();
        final Set<Long> watchedChunks = new HashSet<>();
        final Map<BlockPos, List<BlockPos>> edges = new HashMap<>();
        final ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        boolean directional;
        NetworkBuild(BlockPos start) { pipes.add(start.immutable()); queue.add(start.immutable()); watchedChunks.add(chunk(start)); }

        int advance(ServerLevel level, int budget) {
            int visited = 0;
            while (!queue.isEmpty() && visited < budget) {
                BlockPos current = queue.removeFirst();
                visited++;
                if (!loaded(level, current) || !(level.getBlockEntity(current) instanceof SpiritFluidPipeBlockEntity pipe)) continue;
                List<BlockPos> outgoing = new ArrayList<>();
                watchedChunks.add(chunk(current));
                for (Direction direction : Direction.values()) {
                    BlockPos neighbor = current.relative(direction);
                    watchedChunks.add(chunk(neighbor));
                    if (!loaded(level, neighbor)) continue;
                    FluidSideMode from = pipe.sideMode(direction);
                    if (from == FluidSideMode.CLOSED) continue;
                    if (level.getBlockEntity(neighbor) instanceof SpiritFluidPipeBlockEntity next) {
                        FluidSideMode to = next.sideMode(direction.getOpposite());
                        boolean forward = FluidPipeRouting.canFlow(from, to);
                        boolean backward = FluidPipeRouting.canFlow(to, from);
                        if (forward != backward) directional = true;
                        if (forward) outgoing.add(neighbor.immutable());
                        if ((forward || backward) && pipes.add(neighbor.immutable())) queue.addLast(neighbor.immutable());
                    } else if (level.getCapability(Capabilities.Fluid.BLOCK, neighbor, direction.getOpposite()) != null) {
                        endpoints.add(new Endpoint(current, direction, neighbor.immutable(), direction.getOpposite()));
                    }
                }
                edges.put(current, List.copyOf(outgoing));
            }
            return visited;
        }
        PipeNetwork finish() {
            var orderedEndpoints = endpoints.stream().sorted(Comparator.comparingLong((Endpoint e) -> e.machinePos.asLong())
                    .thenComparingInt(e -> e.machineSide.ordinal())).toList();
            return new PipeNetwork(Set.copyOf(pipes), orderedEndpoints, edges, Set.copyOf(watchedChunks), directional);
        }
    }

    static final class LevelCache {
        private static final int REBUILD_PIPES_PER_TICK = 4096;
        private final Map<BlockPos, PipeNetwork> byPipe = new HashMap<>();
        private final Map<Long, Set<PipeNetwork>> byChunk = new HashMap<>();
        private NetworkBuild building;
        private long budgetTick = Long.MIN_VALUE;
        private int rebuildBudget;

        private PipeNetwork networkAt(ServerLevel level, BlockPos pos) {
            PipeNetwork existing = byPipe.get(pos);
            if (existing != null) return existing;
            if (budgetTick != level.getGameTime()) {
                budgetTick = level.getGameTime();
                rebuildBudget = REBUILD_PIPES_PER_TICK;
            }
            while (rebuildBudget > 0) {
                if (building == null) {
                    if (!loaded(level, pos) || !(level.getBlockEntity(pos) instanceof SpiritFluidPipeBlockEntity)) return null;
                    building = new NetworkBuild(pos);
                }
                rebuildBudget -= building.advance(level, rebuildBudget);
                if (!building.queue.isEmpty()) return null;
                PipeNetwork built = building.finish();
                building = null;
                index(built);
                existing = byPipe.get(pos);
                if (existing != null) return existing;
            }
            return null;
        }
        void index(PipeNetwork built) {
            for (BlockPos pipe : built.pipes) invalidateAt(pipe);
            for (BlockPos pipe : built.pipes) byPipe.put(pipe, built);
            for (long chunk : built.watchedChunks) byChunk.computeIfAbsent(chunk, ignored -> new HashSet<>()).add(built);
        }
        void invalidateAt(BlockPos pos) {
            if (building != null && building.pipes.contains(pos)) building = null;
            PipeNetwork network = byPipe.get(pos);
            if (network != null) remove(network);
        }
        void invalidateChunk(long chunk) {
            if (building != null && building.watchedChunks.contains(chunk)) building = null;
            for (PipeNetwork network : Set.copyOf(byChunk.getOrDefault(chunk, Set.of()))) remove(network);
        }
        private void remove(PipeNetwork network) {
            if (network.routes != null) network.routes.clear();
            for (BlockPos pipe : network.pipes) byPipe.remove(pipe, network);
            for (long chunk : network.watchedChunks) {
                Set<PipeNetwork> networks = byChunk.get(chunk);
                if (networks != null && networks.remove(network) && networks.isEmpty()) byChunk.remove(chunk);
            }
        }
    }
    static final class PipeNetwork {
        final Set<BlockPos> pipes;
        final List<Endpoint> endpoints;
        final Set<Long> watchedChunks;
        final PipeReachability<BlockPos> routes;
        final PipeFlowPulse flow = new PipeFlowPulse();
        long lastTransferTick = Long.MIN_VALUE;
        int sourceCursor, targetCursor;
        PipeNetwork(Set<BlockPos> pipes, List<Endpoint> endpoints, Map<BlockPos, List<BlockPos>> edges, Set<Long> watchedChunks, boolean directional) {
            this.pipes = pipes; this.endpoints = endpoints; this.watchedChunks = watchedChunks;
            // All endpoints in an undirected connected component can exchange fluid.
            routes = directional ? new PipeReachability<>(edges) : null;
        }
        boolean canReach(Object from, Object to) {
            return routes == null || routes.canReach((BlockPos) from, (BlockPos) to);
        }
    }
    record Endpoint(BlockPos pipePos, Direction pipeSide, BlockPos machinePos, Direction machineSide) {}
}
