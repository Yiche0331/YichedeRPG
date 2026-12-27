package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.accessory.AccessoryLightHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AccessoryLightClientData {

    private static final Map<UUID, Integer> LUMINANCE_BY_PLAYER = new ConcurrentHashMap<>();

    private AccessoryLightClientData() {
    }

    public static void update(UUID playerId, int luminance) {
        if (luminance <= 0) {
            LUMINANCE_BY_PLAYER.remove(playerId);
        } else {
            LUMINANCE_BY_PLAYER.put(playerId, Math.min(15, luminance));
        }
    }

    public static int get(UUID playerId) {
        return LUMINANCE_BY_PLAYER.getOrDefault(playerId, 0);
    }

    public static int getForPlayer(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && player.getUUID().equals(minecraft.player.getUUID())) {
            return AccessoryLightHelper.getLanternLuminance(player);
        }
        return get(player.getUUID());
    }

    public static void clear() {
        LUMINANCE_BY_PLAYER.clear();
    }
}
