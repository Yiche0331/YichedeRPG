package com.yichede.yichederrpg.compute;

import com.yichede.yichederrpg.dungeon.HerbRealmArenaLayout;
import com.yichede.yichederrpg.machine.FluidPipeRouting;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import com.yichede.yichederrpg.warship.WarshipRefitRules;
import net.minecraft.core.BlockPos;

import java.util.*;
import java.util.function.IntSupplier;

/** Diagnostic, not a throughput promise: one thread, pre-built inputs, no world or native code. */
public final class ModuleKernelBenchmark {
    private static final int WARMUP = 60, SAMPLES = 200;
    private static volatile Object sink;

    public static void main(String[] args) throws Exception {
        MaintenanceRegressionTest.bootstrapRegistries();
        System.out.printf("Java %s; %d warmup, %d samples per case; elapsed milliseconds%n",
                Runtime.version(), WARMUP, SAMPLES);
        for (int height : new int[]{2, 8}) {
            hull(height, false);
            hull(height, true);
        }
        pipes();
        measure("herb arena plan (no writes)", 43_355, () -> {
            var plan = HerbRealmArenaLayout.createEdits(BlockPos.ZERO);
            sink = plan;
            return plan.size();
        });
    }

    private static void hull(int height, boolean split) {
        Set<BlockPos> cells = new HashSet<>();
        for (int y = 0; y < height; y++) for (int x = 0; x < 64; x++) for (int z = 0; z < 64; z++) {
            boolean detached = split && y == height - 1 && x == 63 && z == 63;
            cells.add(new BlockPos(x, y, detached ? 65 : z));
        }
        // Match the production refit packing order (core first, then HashSet iteration).
        int[] xyz = new int[cells.size() * 3];
        int i = 3;
        for (BlockPos pos : cells) {
            if (pos.equals(BlockPos.ZERO)) continue;
            xyz[i++] = pos.getX();
            xyz[i++] = pos.getY();
            xyz[i++] = pos.getZ();
        }
        String label = "hull " + cells.size() + (split ? " split" : " connected");
        measure(label + " XYZ", split ? 0 : 1, () -> HullConnectivity.DEFAULT.allReachSeeds(xyz, 1) ? 1 : 0);
        measure(label + " Set -> XYZ -> BFS", split ? 0 : 1,
                () -> WarshipRefitRules.connected(cells, BlockPos.ZERO) ? 1 : 0);
    }

    private static void pipes() {
        Map<BlockPos, List<BlockPos>> edges = new HashMap<>();
        for (int x = 0; x < 64; x++) for (int z = 0; z < 64; z++) {
            BlockPos pos = new BlockPos(x, 0, z);
            var links = new ArrayList<BlockPos>(2);
            if (x < 63) links.add(pos.east());
            if (z < 63) links.add(pos.south());
            edges.put(pos, List.copyOf(links));
        }
        measure("directed pipes 4096 (one source)", edges.size(), () -> {
            var result = FluidPipeRouting.reachable(edges, BlockPos.ZERO);
            sink = result;
            return result.size();
        });
    }

    private static void measure(String name, int expected, IntSupplier action) {
        long[] ns = new long[SAMPLES];
        for (int i = -WARMUP; i < SAMPLES; i++) {
            long start = System.nanoTime();
            int actual = action.getAsInt();
            long elapsed = System.nanoTime() - start;
            if (actual != expected) throw new AssertionError(name + ": " + actual);
            if (i >= 0) ns[i] = elapsed;
        }
        Arrays.sort(ns);
        System.out.printf(Locale.ROOT, "%-44s p50 %.3f ms   p95 %.3f ms%n", name,
                ns[SAMPLES / 2 - 1] / 1e6, ns[SAMPLES * 95 / 100 - 1] / 1e6);
    }
}
