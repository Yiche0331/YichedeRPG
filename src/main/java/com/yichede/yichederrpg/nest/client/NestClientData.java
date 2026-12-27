package com.yichede.yichederrpg.nest.client;

public final class NestClientData {
    private static boolean active = false;
    private static String title = "";
    private static String objective = "";
    private static String line1 = "";
    private static String line2 = "";
    private static float progress = 0.0F;

    private NestClientData() {
    }

    public static void update(boolean active, String title, String objective, String line1, String line2, float progress) {
        NestClientData.active = active;
        NestClientData.title = title == null ? "" : title;
        NestClientData.objective = objective == null ? "" : objective;
        NestClientData.line1 = line1 == null ? "" : line1;
        NestClientData.line2 = line2 == null ? "" : line2;
        NestClientData.progress = Math.max(0.0F, Math.min(1.0F, progress));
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
}
