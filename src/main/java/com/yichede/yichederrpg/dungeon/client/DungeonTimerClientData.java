package com.yichede.yichederrpg.dungeon.client;

public final class DungeonTimerClientData {
    private static boolean active;
    private static String dungeonTypeId = "";
    private static long deadlineMillis;
    private static int totalSeconds;
    private static String objective = "";
    public static String objective() { return objective; }

    private DungeonTimerClientData() {
    }

    public static void update(boolean active, String dungeonTypeId, int remainingSeconds, int totalSeconds) {
        update(active, dungeonTypeId, remainingSeconds, totalSeconds, "");
    }
    public static void update(boolean active, String dungeonTypeId, int remainingSeconds, int totalSeconds, String objective) {
        DungeonTimerClientData.objective = objective;
        DungeonTimerClientData.active = active;
        DungeonTimerClientData.dungeonTypeId = dungeonTypeId == null ? "" : dungeonTypeId;
        DungeonTimerClientData.totalSeconds = Math.max(1, totalSeconds);
        DungeonTimerClientData.deadlineMillis = nowMillis() + Math.max(0, remainingSeconds) * 1000L;
    }

    public static boolean isActive() {
        return active;
    }

    public static String dungeonTypeId() {
        return dungeonTypeId;
    }

    public static int remainingSeconds() {
        long remainingMillis = Math.max(0L, deadlineMillis - nowMillis());
        return (int) Math.min(Integer.MAX_VALUE, (remainingMillis + 999L) / 1000L);
    }

    public static float progress() {
        return Math.max(0.0F, Math.min(1.0F, remainingSeconds() / (float) totalSeconds));
    }

    private static long nowMillis() {
        return System.nanoTime() / 1_000_000L;
    }
}
