package com.yichede.yichederrpg.machine;

import com.yichede.yichederrpg.machine.SpiritFluidPipeNetworkManager.LevelCache;
import com.yichede.yichederrpg.machine.SpiritFluidPipeNetworkManager.PipeNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Offline topology tests plus NeoForge fluid transactions with real tanks, no world. */
public final class PipeReachabilityTest {
    public static void run() {
        compareWithBfs();
        boundedRetention();
        invalidation();
        transfers();
        var flow = new PipeFlowPulse();
        int visits = 0;
        for (int tick = 0; tick < 1000; tick += 10) {
            if (flow.refresh(Fluids.WATER, tick)) visits += 4096;
            require(flow.visible(tick + 9), "steady flow");
        }
        require(visits == 4096 && flow.visible(1013) && !flow.visible(1014), "one walk, 24 tick lease");
        require(flow.refresh(Fluids.WATER, 1014) && flow.refresh(Fluids.LAVA, 1015), "restart and color change");
        require(!flow.visible(1) && new PipeFlowPulse().refresh(Fluids.LAVA, 1016), "clock rewind / split");
        System.out.println("PASS: directed pipe BFS parity, bounded source reuse, topology eviction and transfer order.");
    }

    private static void compareWithBfs() {
        Random rng = new Random(61927);
        for (int trial = 0; trial < 80; trial++) {
            int nodes = 2 + rng.nextInt(90);
            Map<Integer, List<Integer>> graph = new HashMap<>();
            for (int i = 0; i < nodes; i++) {
                List<Integer> targets = new ArrayList<>();
                for (int j = rng.nextInt(7); j > 0; j--) targets.add(rng.nextInt(nodes));
                graph.put(i, targets);
            }
            var routes = new PipeReachability<>(graph);
            for (int i = 0; i < nodes; i++) {
                var expected = FluidPipeRouting.reachable(graph, i);
                for (int j = 0; j < nodes; j++) {
                    require(routes.canReach(i, j) == expected.contains(j), "mismatch with BFS");
                }
            }
        }
        var graph = new HashMap<>(Map.of(0, List.of(1)));
        var routes = new PipeReachability<>(graph);
        graph.clear();
        require(routes.canReach(0, 1) && !routes.canReach(1, 0), "snapshot includes target-only sinks");
        require(!routes.canReach(-1, 1) && !routes.canReach(0, -1), "unknown endpoints rejected");
    }

    private static void boundedRetention() {
        Map<Integer, List<Integer>> graph = new HashMap<>();
        for (int i = 0; i < 100; i++) graph.put(i, List.of(i + 1));
        var routes = new PipeReachability<>(graph);
        for (int i = 0; i < 64; i++) require(routes.canReach(i, 100), "chain");
        require(routes.canReach(0, 100) && !routes.canReach(64, 0), "reused row keeps no stale bits");
        require(routes.cachedSources() == 64 && routes.isCached(0) && !routes.isCached(1), "source LRU");
        routes.clear();
        require(routes.cachedSources() == 0 && routes.canReach(1, 100), "cold restart");
        for (int i = 0; i < 16_384; i++) graph.put(i, List.of());
        routes = new PipeReachability<>(graph);
        for (int i = 0; i < 64; i++) require(!routes.canReach(i, 99), "isolated nodes");
        require(routes.cachedSources() == 32, "64 KiB bit budget");
    }

    private static void invalidation() {
        var a = BlockPos.ZERO;
        var b = a.east();
        var c = new BlockPos(500, 0, 0);
        var d = c.east();
        var cache = new LevelCache();
        var left = new PipeNetwork(Set.of(a, b), List.of(), Map.of(a, List.of(b)), Set.of(1L, 2L), true);
        var right = new PipeNetwork(Set.of(c, d), List.of(), Map.of(c, List.of(d)), Set.of(3L), true);
        cache.index(left);
        cache.index(right);
        require(left.canReach(a, b) && right.canReach(c, d), "populate both components");
        cache.invalidateAt(a);
        require(left.routes.cachedSources() == 0 && right.routes.cachedSources() == 1, "local invalidation");
        var reversed = new PipeNetwork(Set.of(a, b), List.of(), Map.of(b, List.of(a)), Set.of(1L, 2L), true);
        cache.index(reversed);
        require(!reversed.canReach(a, b) && reversed.canReach(b, a), "direction change");
        cache.invalidateChunk(2L);
        require(reversed.routes.cachedSources() == 0 && right.routes.cachedSources() == 1, "border chunk eviction");
        var twoWay = new PipeNetwork(Set.of(c, d), List.of(), Map.of(), Set.of(3L), false);
        cache.index(twoWay);
        require(right.routes.cachedSources() == 0, "replacement evicts old routes");
        require(twoWay.routes == null && twoWay.canReach(c, d) && twoWay.canReach(d, c), "no undirected cache");
    }

    private static void transfers() {
        var a = tank(2_000);
        var b = tank(2_000);
        var out = tank(0);
        var blocked = tank(0);
        var ports = List.of(new FluidTransferCycle.Port("a", 1, a, true, false),
                new FluidTransferCycle.Port("b", 2, b, true, false),
                new FluidTransferCycle.Port("blocked", 0, blocked, false, true),
                new FluidTransferCycle.Port("out", 3, out, false, true));
        var routes = new PipeReachability<>(Map.of(0, List.of(1), 1, List.of(3), 2, List.of(3)));
        for (int i = 0; i < 4; i++) {
            var result = FluidTransferCycle.transfer(ports, 1_000, i, i,
                    (source, target) -> routes.canReach((Integer) source, (Integer) target));
            require(result.moved() == 1_000 && blocked.amount(0) == 0, "cycle budget and one-way guard");
            require(a.amount(0) == 2_000 - (i / 2 + 1) * 1_000
                    && b.amount(0) == 2_000 - ((i + 1) / 2) * 1_000, "source rotation");
        }
        require(out.amount(0) == 4_000 && routes.cachedSources() == 2, "volume and source reuse");
    }

    private static SpiritMachineFluidTank tank(int water) {
        var tank = new SpiritMachineFluidTank(1, 4_000, (slot, fluid) -> true, () -> {});
        tank.setAmount(0, Fluids.WATER, water);
        return tank;
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
