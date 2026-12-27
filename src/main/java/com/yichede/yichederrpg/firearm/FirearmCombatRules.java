package com.yichede.yichederrpg.firearm;

/** Per-trigger budgets, independent of client timing and pellet count. */
public final class FirearmCombatRules {
    public static final int INPUT_BUFFER_TICKS = 3;
    private FirearmCombatRules() {}

    public static double sustainedShotsPerSecond(int magazine, int cooldown, int reload) {
        return 20.0 * magazine / ((magazine - 1.0) * cooldown + Math.max(cooldown, reload + 1));
    }

    public static float growthPerShot(int magazine, int cooldown, int reload, String weaponId) {
        double role = switch (weaponId) {
            case "yichederrpg:spirit_sniper" -> 1.10;
            case "yichederrpg:starpath_spirit_gun" -> 1.15;
            case "yichederrpg:spirit_machine_gun" -> 0.90;
            case "yichederrpg:spirit_shotgun" -> 1.05;
            default -> 1.0;
        };
        return (float) (4.0 * role / sustainedShotsPerSecond(magazine, cooldown, reload));
    }

    public static float perPellet(float shotBudget, int pellets) {
        return shotBudget / Math.max(1, pellets);
    }

    public static boolean canBuffer(long now, long ready) {
        return ready > now && ready - now <= INPUT_BUFFER_TICKS;
    }
}
