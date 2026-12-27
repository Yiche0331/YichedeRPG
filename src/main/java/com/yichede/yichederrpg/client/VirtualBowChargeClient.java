package com.yichede.yichederrpg.client;

import net.minecraft.client.player.LocalPlayer;

public final class VirtualBowChargeClient {
    private static boolean charging;
    private static long startGameTime;

    private VirtualBowChargeClient() {
    }

    public static void start(LocalPlayer player) {
        if (player == null) {
            stop();
            return;
        }
        charging = true;
        startGameTime = player.level().getGameTime();
    }

    public static void stop() {
        charging = false;
        startGameTime = 0L;
    }

    public static boolean isCharging() {
        return charging;
    }

    public static int getUsedTicks(LocalPlayer player) {
        if (!charging || player == null) {
            return 0;
        }
        return (int) Math.max(0L, player.level().getGameTime() - startGameTime);
    }
}
