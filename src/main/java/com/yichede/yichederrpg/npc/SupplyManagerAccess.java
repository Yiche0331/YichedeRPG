package com.yichede.yichederrpg.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;

public final class SupplyManagerAccess {
    public static final String NPC_TYPE = "supply_manager";
    private static final double USE_DISTANCE = 7.0D;

    private SupplyManagerAccess() {
    }

    public static boolean isNear(ServerPlayer player) {
        return player.level().getEntitiesOfClass(
                        Villager.class,
                        player.getBoundingBox().inflate(USE_DISTANCE),
                        villager -> NPC_TYPE.equals(villager.getPersistentData()
                                .getStringOr("yichederrpg:npc_type", "")) && !villager.isRemoved())
                .stream()
                .anyMatch(villager -> villager.distanceToSqr(player) <= USE_DISTANCE * USE_DISTANCE);
    }
}
