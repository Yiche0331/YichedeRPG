package com.yichede.yichederrpg.progression;

/** Shared 1-500 balancing arithmetic. No world/config/client state, suitable for regression tests. */
public final class CombatBalance {
    private CombatBalance() {}
    public static int level(int value) { return Math.clamp(value, 1, LifeRank.MAX_LEVEL); }
    public static double soft(double rating, double cap, double half) {
        if (Double.isNaN(rating) || rating <= 0) return 0;
        if (Double.isInfinite(rating)) return cap;
        return cap * (rating / (rating + half));
    }
    public static double attackSpeed(double agility) { return soft(agility, 100, 1000); }
    public static double moveSpeed(double agility) { return soft(agility, 40, 600); }
    public static double criticalChance(double luck) { return 5 + soft(luck, 75, 750); }
    public static double criticalDamage(double luck) { return 200 + soft(luck, 300, 600); }
    public static double cooldown(double intelligence) { return soft(intelligence, 60, 1200); }
    public static double evasion(double agility, double luck) { return soft(Math.max(0, agility) + Math.max(0, luck) * 0.5, 60, 450); }
    public static double reduction(double rating, double cap) { return soft(rating, Math.clamp(cap, 0, 99), 240); }

    // Fixed world-origin geography, never follows the player's level. First 250 blocks remain Lv.1.
    public static int wildernessLevel(double x, double z) {
        double distance = Math.hypot(x, z);
        if (Double.isNaN(distance)) return 1;
        return (int) Math.clamp(1 + Math.floor(Math.max(0, distance - 250) / 50), 1, LifeRank.MAX_LEVEL);
    }
    public static double monsterHealth(int level) {
        double n = level(level) - 1;
        return 1 + 0.045 * n + 0.00006 * n * n;
    }
    public static double monsterDamage(int level) { return 1 + 0.035 * (level(level) - 1); }
    public static double levelRewardMultiplier(int playerLevel, int monsterLevel) {
        int player = level(playerLevel), monster = level(monsterLevel);
        double tolerance = Math.max(3, player * 0.10);
        double excess = Math.max(0, player - monster - tolerance);
        double scale = Math.max(10, player * 0.25);
        return Math.max(0.05, Math.exp(-2 * excess / scale));
    }
    public static int reward(double value) {
        if (Double.isNaN(value) || value <= 0) return 0;
        return (int) Math.min(Integer.MAX_VALUE, Math.floor(value));
    }
    public static int monsterExperience(int level, double rarity, double exponent, double dungeonMultiplier) {
        return reward((20 + 6 * Math.pow(level(level), Math.clamp(exponent, 0, 10)))
                * Math.max(0, rarity) * Math.max(0, dungeonMultiplier));
    }
}
