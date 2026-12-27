package com.yichede.yichederrpg.progression;

/** Shared deterministic arithmetic; independent of world, class, config loading and client state. */
public final class LifeGrowthRules {
    private static final long[] TOTAL = new long[LifeRank.MAX_LEVEL + 1];
    static { for (int i = 1; i < TOTAL.length; i++) TOTAL[i] = TOTAL[i - 1] + xpNeeded(i - 1); }
    private LifeGrowthRules() {}

    public static int xpNeeded(int level) {
        long n = Math.max(0, Math.min(LifeRank.MAX_LEVEL, level));
        return (int) (40 + 12 * n + (6 * n * n + 4) / 5);
    }
    public static long totalXp(int level) { return TOTAL[Math.max(0, Math.min(LifeRank.MAX_LEVEL, level))]; }
    public static int xpToLevel(int level, double fraction, int target) {
        if (level >= target) return 0;
        int safe = Math.clamp(level, 0, LifeRank.MAX_LEVEL);
        double progress = Double.isFinite(fraction) ? Math.clamp(fraction, 0.0, 0.999999) : 0.0;
        long needed = totalXp(target) - totalXp(safe + 1)
                + (long) Math.ceil((1.0 - progress) * xpNeeded(safe));
        return (int) Math.clamp(needed, 0, Integer.MAX_VALUE);
    }
    public static int pointBudget(int level, int baseRate) {
        long n = Math.max(0, Math.min(LifeRank.MAX_LEVEL, level));
        return (int) (n * Math.max(0, Math.min(20, baseRate)) + n * (n - 1) / 500);
    }
    public static long reserveLimit(LifeRank rank) {
        return rank.hasNext() ? (long) xpNeeded(rank.lastLevel()) + xpNeeded(rank.next().firstLevel()) : 0;
    }
    public static boolean ready(LifeRank rank, int level, long reserve) {
        return rank.hasNext() && level == rank.lastLevel() && reserve >= xpNeeded(level);
    }
    public static double rankProgress(LifeRank rank, int level, double fraction, long reserve) {
        long start = totalXp(rank.firstLevel());
        long end = totalXp(rank.hasNext() ? rank.next().firstLevel() : LifeRank.MAX_LEVEL);
        double current = totalXp(level) + (Double.isFinite(fraction) ? Math.clamp(fraction, 0.0, 1.0) : 0.0) * xpNeeded(level);
        if (level == rank.lastLevel() && rank.hasNext()) current += Math.min(Math.max(0, reserve), xpNeeded(level));
        return Math.clamp((current - start) / Math.max(1L, end - start), 0.0, 1.0);
    }
}
