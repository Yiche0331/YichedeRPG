package com.yichede.yichederrpg.dungeon;

/** Pure policy shared by server validation, presentation and offline regression tests. */
public final class DungeonRules {
    private DungeonRules() {}
    public static int challenge(int requested, int recommended, int minimum) {
        return Math.max(minimum, Math.min(500, requested == 0 ? recommended : requested));
    }
    public static int rankForLevel(int level) {
        if (level >= 400) return 6;
        if (level >= 300) return 5;
        if (level >= 200) return 4;
        if (level >= 100) return 3;
        if (level >= 50) return 2;
        return level >= 20 ? 1 : 0;
    }
    public static int objectiveCount(int difficulty) { return 2 + Math.clamp(difficulty, 0, 2); }
    public static int retries(int difficulty) { return difficulty == 0 ? Integer.MAX_VALUE : difficulty == 1 ? 3 : 1; }
    public static double healthScale(int members, int difficulty) {
        return (1 + .35 * Math.pow(Math.max(0, members - 1), .8)) * (1 + .20 * Math.clamp(difficulty, 0, 2));
    }
    public static double damageScale(int difficulty) { return 1 + .10 * Math.clamp(difficulty, 0, 2); }
    public static int rewardBottles(int level, int difficulty) {
        return Math.min(64, (6 + Math.clamp(level, 1, 500) / 25) * (2 + Math.clamp(difficulty, 0, 2)) / 2);
    }
}
