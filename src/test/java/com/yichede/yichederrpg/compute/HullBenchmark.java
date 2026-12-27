package com.yichede.yichederrpg.compute;

import com.yichede.yichederrpg.warship.WarshipRefitRules;
import net.minecraft.core.BlockPos;
import java.nio.file.Path;
import java.util.*;

/** Interleaved end-to-end comparison. Start from identical, already built BlockPos sets. */
public final class HullBenchmark {
    private static final int WARMUP = 80, SAMPLES = 200;

    public static void main(String[] args) {
        var rust = new RustHullConnectivity(Path.of(args[0]));
        HullConnectivity[] backends = {JavaHullConnectivity::allReachSeeds, GridHullConnectivity.INSTANCE, rust};
        for (var backend : backends) HullConnectivityTest.verify(backend);
        System.out.println("PASS: all three backends matched the oracle. Java " + Runtime.version()
                + "; " + WARMUP + " warmup, " + SAMPLES + " timed samples each; includes packing + native copy.");
        run("deck", 64, 2, false, false, backends);
        run("deck split", 64, 2, false, true, backends);
        run("solid", 64, 8, false, false, backends);
        run("solid split", 64, 8, false, true, backends);
        run("sparse", 128, 2, true, false, backends);
        run("sparse split", 128, 2, true, true, backends);
        run("small", 8, 4, false, false, backends);
        var frame = new HashSet<BlockPos>();
        for (int y = 0; y < 4; y++) for (int x = 0; x < 96; x++) for (int z = 0; z < 96; z++)
            if (x % 6 == 0 || z % 6 == 0) frame.add(new BlockPos(x, y, z));
        measure("frame", frame, false, backends);
    }

    private static void run(String shape, int width, int height, boolean sparse, boolean split,
                            HullConnectivity[] backends) {
        var cells = new HashSet<BlockPos>();
        int top = sparse ? 31 : height - 1;
        if (sparse) for (int y = 1; y < top; y++) cells.add(new BlockPos(0, y, 0));
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) for (int z = 0; z < width; z++) {
            if (sparse && y > 0 && x == width - 1 && z >= width - (top - 1)) continue;
            cells.add(new BlockPos(x, sparse ? y * top : y, z));
        }
        if (split) {
            cells.remove(new BlockPos(width - 1, 0, width - 1));
            cells.add(new BlockPos(width - 1, 0, width + 1));
        }
        if (cells.size() != width * width * height) throw new AssertionError("fixture size");
        measure(shape, cells, split, backends);
    }

    private static void measure(String shape, Set<BlockPos> cells, boolean split, HullConnectivity[] backends) {
        var times = new long[backends.length][SAMPLES];
        for (int i = -WARMUP; i < SAMPLES; i++) {
            for (int j = 0; j < backends.length; j++) {
                int k = Math.floorMod(i + j, backends.length);
                long start = System.nanoTime();
                boolean result = WarshipRefitRules.connected(cells, BlockPos.ZERO, backends[k]);
                long elapsed = System.nanoTime() - start;
                if (result == split) throw new AssertionError(shape + " result " + k);
                if (i >= 0) times[k][i] = elapsed;
            }
        }
        System.out.printf(Locale.ROOT, "%-13s %5d p50/p95 ms", shape, cells.size());
        int index = 0;
        for (String name : List.of("hash", "grid", "rust")) {
            long[] ns = times[index++];
            Arrays.sort(ns);
            System.out.printf(Locale.ROOT, " %s %.4f/%.4f", name, ns[SAMPLES / 2 - 1] / 1e6,
                    ns[SAMPLES * 95 / 100 - 1] / 1e6);
        }
        System.out.println();
    }
}
