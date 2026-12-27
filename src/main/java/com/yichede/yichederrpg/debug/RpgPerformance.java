package com.yichede.yichederrpg.debug;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Server-thread-only rolling totals. No player identities, worlds or per-event history. */
public enum RpgPerformance {
    ATTRIBUTES("屬性更新"), SKILLS("被動技能"), MONSTERS("怪物更新"),
    SHIPS("戰艦運作"), REFIT("戰艦拆除"), BULLETS("槍械彈道"), VISUALS("特效送出"),
    DUNGEON("副本入場與維護"), TERRAIN("遭遇場地施工"), RAID("空島防衛"), PIPES("靈液管網");

    private static final int WINDOW = 1200;
    private static final RpgPerformance[] SYSTEMS = values();
    private static int cursor, ticks;
    private static final long[][] terrain = new long[3][WINDOW];
    private static long preloads, misses, renewals;

    /** Per completed job, not per player. At most one admission and one pool completion per tick. */
    public enum DungeonWait {
        PREPARED("已備入場"), FRESH("現建入場"), REFILL("背景補場");

        private final String label;
        private final long[] samples = new long[WINDOW];
        private long pending;
        DungeonWait(String label) { this.label = label; }

        public void completed(long elapsedNanos) {
            if (running && Thread.currentThread() == owner) pending = Math.max(1, elapsedNanos);
        }

        private void report(List<String> lines) {
            long[] sorted = Arrays.stream(samples).filter(value -> value > 0).sorted().toArray();
            int n = sorted.length;
            if (n == 0) return;
            double mean = Arrays.stream(sorted).average().orElseThrow();
            lines.add(String.format(Locale.ROOT, "副本%s｜%d 場｜平均 %.2f 秒｜P95 %.2f 秒",
                    label, n, mean / 1e9, sorted[(n * 95 - 1) / 100] / 1e9));
        }
    }
    private static final DungeonWait[] WAITS = DungeonWait.values();

    public static void terrainRequest(boolean onDemand) {
        if (!running || Thread.currentThread() != owner) return;
        if (onDemand) misses++; else preloads++;
    }

    public static void terrainRenewed() {
        if (running && Thread.currentThread() == owner) renewals++;
    }

    private static boolean running;
    private static Thread owner;

    private final String label;
    private final long[] times = new long[WINDOW];
    private final long[] counts = new long[WINDOW];
    private long pendingTime, pendingCount;

    RpgPerformance(String label) { this.label = label; }

    /** With profiling off, try-with-resources receives null: no clock read, closure or allocation. */
    public Scope sample() {
        if (!running || Thread.currentThread() != owner) return null;
        return new Scope();
    }

    public final class Scope implements AutoCloseable {
        private final long start = System.nanoTime();
        private Scope() {}
        @Override public void close() {
            record(System.nanoTime() - start);
        }
    }

    void record(long nanos) {
        pendingTime += nanos;
        pendingCount++;
    }

    public static void start() {
        clear();
        running = true;
        owner = Thread.currentThread();
    }

    public static void stop() {
        running = false;
        owner = null;
    }

    public static void clear() {
        cursor = ticks = 0;
        preloads = misses = renewals = 0;
        for (var counters : terrain) Arrays.fill(counters, 0);
        for (var wait : WAITS) {
            wait.pending = 0;
            Arrays.fill(wait.samples, 0);
        }
        for (var metric : SYSTEMS) {
            metric.pendingTime = metric.pendingCount = 0;
            Arrays.fill(metric.times, 0);
            Arrays.fill(metric.counts, 0);
        }
    }

    public static void finishTick() {
        if (!running || Thread.currentThread() != owner) return;
        for (var metric : SYSTEMS) {
            metric.times[cursor] = metric.pendingTime;
            metric.counts[cursor] = metric.pendingCount;
            metric.pendingTime = metric.pendingCount = 0;
        }
        for (var wait : WAITS) {
            wait.samples[cursor] = wait.pending;
            wait.pending = 0;
        }
        terrain[0][cursor] = preloads;
        terrain[1][cursor] = misses;
        terrain[2][cursor] = renewals;
        preloads = misses = renewals = 0;
        cursor = (cursor + 1) % WINDOW;
        ticks = Math.min(ticks + 1, WINDOW);
    }

    record Stats(long calls, double mean, long p95, long peak) {}

    Stats stats() {
        if (ticks == 0) return new Stats(0, 0, 0, 0);
        long[] copy = Arrays.copyOf(times, ticks);
        Arrays.sort(copy);
        long calls = 0, total = 0;
        for (int i = 0; i < ticks; i++) {
            calls += counts[i];
            total += times[i];
        }
        return new Stats(calls, (double) total / ticks, copy[(ticks * 95 - 1) / 100], copy[ticks - 1]);
    }

    public static List<String> report() {
        List<String> lines = new ArrayList<>();
        lines.add("[RPG] " + (running ? "採樣中" : "已停止") + "｜近 " + ticks + " 刻｜平均 / P95 / 最高 ms/刻｜呼叫數");
        for (var metric : SYSTEMS) {
            Stats s = metric.stats();
            if (s.calls == 0) continue;
            lines.add(String.format(Locale.ROOT, "%s：%.4f / %.4f / %.4f｜%d",
                    metric.label, s.mean / 1e6, s.p95 / 1e6, s.peak / 1e6, s.calls));
        }
        long reads = Arrays.stream(terrain[0]).sum(), cold = Arrays.stream(terrain[1]).sum(), kept = Arrays.stream(terrain[2]).sum();
        if (reads + cold + kept > 0)
            lines.add("副本準備｜預載請求 " + reads + "｜按需補載 " + cold + "｜續期 " + kept);
        for (var wait : WAITS) wait.report(lines);
        if (ticks == 0) lines.add("使用 /rpg perf start 開始，稍後輸入 /rpg perf 查看。");
        return lines;
    }
}
