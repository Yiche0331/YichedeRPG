package com.yichede.yichederrpg.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;

import java.util.OptionalInt;

public final class RpgMenuBridge {
    private RpgMenuBridge() {
    }

    public static OptionalInt open(ServerPlayer player, MenuProvider provider) {
        return openResult(player, provider);
    }

    public static void open(Player player, MenuProvider provider) {
        openResult(player, provider);
    }

    public static OptionalInt openResult(Player player, MenuProvider provider) {
        if (player == null || provider == null) {
            return OptionalInt.empty();
        }
        return player.openMenu(provider);
    }
}
