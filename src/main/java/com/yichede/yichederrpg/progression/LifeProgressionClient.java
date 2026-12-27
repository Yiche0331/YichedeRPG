package com.yichede.yichederrpg.progression;

/** Server snapshots; never grants advancement locally. */
public final class LifeProgressionClient {
    private static LifeRank rank = LifeRank.MORTAL;
    private static long reserve;
    private static int trialTicks;
    private LifeProgressionClient() {}
    public static LifeRank rank() { return rank; }
    public static long reserve() { return reserve; }
    public static int trialTicks() { return trialTicks; }
    public static void update(int id, long xp, int ticks) {
        rank = LifeRank.byId(id);
        reserve = Math.clamp(xp, 0L, LifeGrowthRules.reserveLimit(rank));
        trialTicks = Math.clamp(ticks, 0, LifeProgression.TRIAL_TICKS);
    }
    public static void clear() { update(0, 0, 0); }
}
