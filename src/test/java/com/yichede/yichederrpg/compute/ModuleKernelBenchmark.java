package com.yichede.yichederrpg.compute;

import com.yichede.yichederrpg.dungeon.HerbRealmArenaLayout;
import com.yichede.yichederrpg.dungeon.HerbRealmDungeon;
import com.yichede.yichederrpg.dungeon.DungeonTemplateTest;
import com.yichede.yichederrpg.machine.FluidPipeRouting;
import com.yichede.yichederrpg.machine.PipeReachability;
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
        BlockPos origin = new BlockPos(4096, 80, -12345);
        var original = DungeonTemplateTest.uncachedGarden(origin);
        if (original.size() != 43_355 || !original.equals(HerbRealmArenaLayout.createEdits(origin)))
            throw new AssertionError("Translated arena plan mismatch");
        int checksum = walk(original);
        measure("herb arena original incl. full traversal", checksum,
                () -> walk(DungeonTemplateTest.uncachedGarden(origin)));
        measure("herb arena cached incl. full traversal", checksum,
                () -> walk(HerbRealmArenaLayout.createEdits(origin)));
    }

    private static int walk(List<HerbRealmDungeon.Edit> plan) {
        int sum = 1;
        for (var edit : plan)
            sum = sum * 31 + Long.hashCode(edit.pos().asLong()) + edit.state().hashCode() + edit.flags();
        return sum;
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
        var target = new BlockPos(63, 0, 63);
        var starts = new BlockPos[16];
        for (int i = 0; i < starts.length; i++) starts[i] = new BlockPos(i, 0, 0);
        measure("directed pipes build index + first query", 1, () ->
                new PipeReachability<>(edges).canReach(BlockPos.ZERO, target) ? 1 : 0);
        var indexed = new PipeReachability<>(edges);
        measure("directed pipes cold index search", 1, () -> {
            indexed.clear();
            return indexed.canReach(BlockPos.ZERO, target) ? 1 : 0;
        });
        measure("directed pipes old 16 sources", starts.length, () -> {
            int hits = 0;
            for (var from : starts) if (FluidPipeRouting.reachable(edges, from).contains(target)) hits++;
            return hits;
        });
        measure("directed pipes cached 16 sources", starts.length, () -> {
            int hits = 0;
            for (var from : starts) if (indexed.canReach(from, target)) hits++;
            return hits;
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
        System.out.printf(Locale.ROOT, "%-44s p50 %.6f ms   p95 %.6f ms%n", name,
                ns[SAMPLES / 2 - 1] / 1e6, ns[SAMPLES * 95 / 100 - 1] / 1e6);
    }
}
