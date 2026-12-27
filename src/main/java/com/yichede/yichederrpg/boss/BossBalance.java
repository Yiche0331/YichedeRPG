package com.yichede.yichederrpg.boss;

import com.yichede.yichederrpg.progression.CombatBalance;

/** Fixed encounter budgets, never a measurement of the current player's damage. */
public final class BossBalance {
    public enum Profile {
        FIVE_DOMAIN(180, 1.0, 0.45), RIFT(270, 1.10, 0.50),
        WORLD(450, 1.15, 0.60), RAID(210, 1.05, 0.45), CAVE(240, 1.05, 0.50);
        public final int targetSeconds;
        public final double attackFactor, extraPlayerHealth;
        Profile(int seconds, double attack, double party) {
            targetSeconds = seconds; attackFactor = attack; extraPlayerHealth = party;
        }
    }
    private BossBalance() {}
    public static int level(int value) { return CombatBalance.level(value); }
    public static double referenceDps(int value) {
        double level = level(value);
        return 6 + 0.6 * level + 0.002 * level * level;
    }
    public static double reduction(int value) {
        double level = level(value);
        return 20 + 15 * level / (level + 150);
    }
    public static double health(Profile profile, int level) {
        return referenceDps(level) * profile.targetSeconds * (1 - reduction(level) / 100);
    }
    public static double attack(Profile profile, int value) {
        return (6 + 0.55 * level(value)) * profile.attackFactor;
    }
    public static double partyMultiplier(Profile profile, int participants) {
        return 1 + profile.extraPlayerHealth * Math.max(0, Math.min(256, participants) - 1);
    }
    public static double preserveHealthRatio(double health, double oldMax, double newMax) {
        return Math.max(0, Math.min(1, health / Math.max(1, oldMax))) * newMax;
    }
    public static double rootHealing(double maxHealth, boolean landed) {
        return landed ? Math.max(0, maxHealth) * 0.01 : 0;
    }
    public record Control(int stacks, long resetAt, long activeUntil, int duration) {}
    /** Overlaps never refresh control. Three applications then recovery; spam cannot extend immunity. */
    public static Control control(int stacks, long resetAt, long activeUntil, long now, int requested) {
        stacks = Math.max(0, Math.min(3, stacks));
        if (requested <= 0 || now < activeUntil) return new Control(stacks, resetAt, activeUntil, 0);
        if (now >= resetAt) stacks = 0;
        if (stacks >= 3) return new Control(stacks, resetAt, activeUntil, 0);
        int duration = Math.max(1, Math.min(40, requested) >> stacks);
        return new Control(stacks + 1, now + duration + 200, now + duration, duration);
    }
}
