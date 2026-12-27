package com.yichede.yichederrpg.hubraid.client;

public final class HubRaidClientData {
    private static boolean active;
    private static String title = "";
    private static String objective = "";
    private static String line1 = "";
    private static String line2 = "";
    private static float progress;
    private static float crackProgress;

    private HubRaidClientData() {
    }

    public static void update(boolean active, String title, String objective, String line1, String line2,
                              float progress, float crackProgress) {
        HubRaidClientData.active = active;
        HubRaidClientData.title = title == null ? "" : title;
        HubRaidClientData.objective = objective == null ? "" : objective;
        HubRaidClientData.line1 = line1 == null ? "" : line1;
        HubRaidClientData.line2 = line2 == null ? "" : line2;
        HubRaidClientData.progress = Math.max(0.0F, Math.min(1.0F, progress));
        HubRaidClientData.crackProgress = Math.max(0.0F, Math.min(1.0F, crackProgress));
    }

    public static boolean isActive() {
        return active;
    }

    public static String title() {
        return title;
    }

    public static String objective() {
        return objective;
    }

    public static String line1() {
        return line1;
    }

    public static String line2() {
        return line2;
    }

    public static float progress() {
        return progress;
    }

    public static float crackProgress() {
        return crackProgress;
    }
}
