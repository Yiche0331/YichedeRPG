package com.yichede.yichederrpg.warship;

/** Shared lifecycle and resource policy; no client or registry dependencies. */
public final class WarshipOperationalRules {
    public static final int ACTIVE = 0, DESCENDING = 1, GROUNDED = 2, PARKED = 3, SLEEPING = 4, RECOVERING = 5;
    public static final int SLEEP_DELAY = 20 * 30;
    public static final int RESERVE_SECONDS = 30;
    private WarshipOperationalRules() {}
    public static boolean disabled(int state) { return state == DESCENDING || state == GROUNDED; }
    public static int cruisePerTick(int mass) { return Math.max(1, mass / 4096); }
    public static int reserve(int mass) { return cruisePerTick(mass) * 20 * RESERVE_SECONDS; }
    public static boolean optionalPower(long available, int cost, int mass) { return available - cost >= reserve(mass); }
    public static int enduranceSeconds(long available, int consumptionPerSecond) {
        return consumptionPerSecond <= 0 ? -1 : (int) Math.min(Integer.MAX_VALUE, available / consumptionPerSecond);
    }
    public static boolean canSleep(int state, int idleTicks, boolean occupied, boolean damagedRecently) {
        return (state == PARKED || state == GROUNDED) && idleTicks >= SLEEP_DELAY && !occupied && !damagedRecently;
    }
    public static float heading(float rotation, float localBow) {
        float result = (rotation + localBow) % 360;
        return result >= 180 ? result - 360 : result < -180 ? result + 360 : result;
    }
}
