package com.yichede.yichederrpg.compute;

import com.yichede.yichederrpg.dungeon.DungeonRustTrial;
import com.yichede.yichederrpg.firearm.BallisticsRustTrial;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import com.yichede.yichederrpg.warship.CollisionRustTrial;
import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.LongSupplier;

/** Identical paired workloads in independent JVMs. Diagnostics only; no absolute timing gate. */
public final class TrialBench {
    private static final int WARMUP = 120, SAMPLES = 240;
    private static volatile long sink;

    public static void main(String[] args) throws Throwable {
        MaintenanceRegressionTest.bootstrapRegistries();
        System.out.printf("Java %s; %d warmup / %d measured; time per operation%n", Runtime.version(), WARMUP, SAMPLES);
        try (var arena = Arena.ofConfined()) {
            var symbols = SymbolLookup.libraryLookup(Path.of(args[0]).toAbsolutePath(), arena);
            if (Boolean.getBoolean("test.dungeonOnly")) {
                DungeonRustTrial.run(symbols);
                return;
            }
            CollisionRustTrial.run(symbols);
            DungeonRustTrial.run(symbols);
            BallisticsRustTrial.run(symbols);
        }
    }

    public static void compare(String id, int repetitions, LongSupplier javaAction, LongSupplier rustAction) {
        long[][] times = new long[2][SAMPLES];
        long[] values = new long[2];
        for (int i = -WARMUP; i < SAMPLES; i++) {
            for (int j = 0; j < 2; j++) {
                int side = (i + j) & 1;
                LongSupplier action = side == 0 ? javaAction : rustAction;
                long sum = 1;
                long start = System.nanoTime();
                for (int r = 0; r < repetitions; r++) sum = sum * 31 + action.getAsLong();
                long elapsed = System.nanoTime() - start;
                sink = sum;
                values[side] = sum;
                if (i >= 0) times[side][i] = elapsed;
            }
            if (values[0] != values[1]) throw new AssertionError(id + " mismatch at " + i);
        }
        double scale = 1.0 / repetitions;
        Arrays.sort(times[0]);
        Arrays.sort(times[1]);
        int mid = SAMPLES / 2 - 1, tail = SAMPLES * 95 / 100 - 1;
        System.out.printf(Locale.ROOT, "TRIAL %s x%d ns p50/p95 Java %.2f %.2f Rust %.2f %.2f%n",
                id, repetitions, times[0][mid]*scale, times[0][tail]*scale, times[1][mid]*scale, times[1][tail]*scale);
    }
}
