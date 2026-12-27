package com.yichede.yichederrpg.warship;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.*;
import net.minecraft.core.BlockPos;

/** Optional, non-gating microbenchmark. Excludes hooks, block access, drops, and live fuel/thrust. */
public final class RefitPlanBenchmark {
    private static final int SAMPLES = 80;
    private static final ThreadMXBean ALLOCATIONS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    public static void main(String[] args) {
        if (!ALLOCATIONS.isThreadAllocatedMemorySupported()) throw new IllegalStateException("unsupported JVM");
        ALLOCATIONS.setThreadAllocatedMemoryEnabled(true);
        for (int n : new int[]{8192, 32768}) measure(n);
    }

    private static void measure(int size) {
        var positions = new ArrayList<BlockPos>(size);
        var index = new HashMap<BlockPos, Boolean>();
        for (int i = 0; i < size; i++) {
            var pos = new BlockPos(i % 32, i / 1024, i / 32 % 32);
            index.put(pos, true);
            positions.add(pos);
        }
        long[][] times = new long[2][SAMPLES];
        long[][] bytes = new long[2][SAMPLES];
        for (int round = -40; round < SAMPLES; round++) {
            var excluded = Set.of(positions.get(size - 1 - (round & 31)));
            for (int slot = 0; slot < 2; slot++) {
                int mode = (slot + round) & 1;
                long before = ALLOCATIONS.getCurrentThreadAllocatedBytes();
                long start = System.nanoTime();
                for (int hook = 0; hook < 2; hook++) {
                    String error;
                    if (mode == 0) {
                        // 1.1.194: construct the remaining set and run connectivity on both sides.
                        var kept = new HashSet<BlockPos>();
                        for (BlockPos p : positions) if (!excluded.contains(p)) kept.add(p);
                        error = WarshipRefitRules.removalError(kept, BlockPos.ZERO, 1, false, Integer.MAX_VALUE, true);
                    } else {
                        error = WarshipRefitRules.removalError(index.keySet(), excluded, BlockPos.ZERO, 1,
                                false, Integer.MAX_VALUE, true, hook == 1);
                    }
                    if (error != null) throw new AssertionError(error);
                }
                long elapsed = System.nanoTime() - start;
                long allocated = ALLOCATIONS.getCurrentThreadAllocatedBytes() - before;
                if (round >= 0) {
                    times[mode][round] = elapsed;
                    bytes[mode][round] = allocated;
                }
            }
        }
        for (int i = 0; i < 2; i++) {
            Arrays.sort(times[i]);
            Arrays.sort(bytes[i]);
            System.out.printf(Locale.ROOT, "refit size=%d mode=%s median=%.4f ms p95=%.4f ms allocation=%d bytes%n",
                    size, i == 0 ? "rebuild-twice" : "stable-index", times[i][39] / 1e6,
                    times[i][75] / 1e6, bytes[i][39]);
        }
    }
}
