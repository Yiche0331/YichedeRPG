package com.yichede.yichederrpg.client;

import net.minecraft.world.entity.player.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SwordFlightClientData {
    private static final Set<UUID> ACTIVE = ConcurrentHashMap.newKeySet();

    private SwordFlightClientData() {
    }

    public static void update(UUID playerId, boolean active) {
        if (playerId == null) {
            return;
        }
        if (active) {
            ACTIVE.add(playerId);
        } else {
            ACTIVE.remove(playerId);
        }
    }

    public static boolean isActive(Player player) {
        return player != null && ACTIVE.contains(player.getUUID());
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
