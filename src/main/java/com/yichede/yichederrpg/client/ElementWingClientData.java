package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.skill.skills.ElementWingFlightSkill;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ElementWingClientData {
    private static final Map<UUID, ElementWingFlightSkill.WingType> ACTIVE = new ConcurrentHashMap<>();

    private ElementWingClientData() {
    }

    public static void update(UUID playerId, String wingTypeId) {
        if (playerId == null) {
            return;
        }
        ElementWingFlightSkill.WingType wingType = ElementWingFlightSkill.WingType.fromId(wingTypeId);
        if (wingType == null) {
            ACTIVE.remove(playerId);
            return;
        }
        ACTIVE.put(playerId, wingType);
    }

    public static ElementWingFlightSkill.WingType get(Player player) {
        return player == null ? null : ACTIVE.get(player.getUUID());
    }

    public static void clear() {
        ACTIVE.clear();
    }
}
