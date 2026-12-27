package com.yichede.yichederrpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;

public final class RpgClientBridge {
    private RpgClientBridge() {
    }

    public static Minecraft minecraft() {
        return Minecraft.getInstance();
    }

    public static LocalPlayer player() {
        return minecraft().player;
    }

    public static ClientLevel level() {
        return minecraft().level;
    }

    public static boolean hasPlayer() {
        return player() != null;
    }

    public static boolean hasLevel() {
        return level() != null;
    }

    public static Screen screen() {
        var gui = minecraft().gui;
        return gui == null ? null : gui.screen();
    }

    public static boolean hasScreen() {
        return screen() != null;
    }

    public static boolean hideGui() {
        var gui = minecraft().gui;
        return gui != null && gui.hud.isHidden();
    }

    public static void setScreen(Screen screen) {
        var gui = minecraft().gui;
        if (gui != null) gui.setScreen(screen);
    }
}
