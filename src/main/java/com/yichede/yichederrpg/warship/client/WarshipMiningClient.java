package com.yichede.yichederrpg.warship.client;

import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.network.RequestWarshipMinePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;

public final class WarshipMiningClient {
    private WarshipMiningClient() {
    }

    public static void clientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null
                || com.yichede.yichederrpg.client.RpgClientBridge.hasScreen()
                || !minecraft.options.keyAttack.isDown()) {
            return;
        }
        SpiritWarshipEntity ship = null;
        Entity vehicle = minecraft.player.getVehicle();
        if (vehicle instanceof SpiritWarshipEntity ridingShip) {
            return;
        } else if (minecraft.hitResult instanceof EntityHitResult entityHit
                && entityHit.getEntity() instanceof SpiritWarshipEntity hitShip) {
            ship = hitShip;
        }
        if (ship == null) {
            for (SpiritWarshipEntity nearby : minecraft.level.getEntitiesOfClass(
                    SpiritWarshipEntity.class, minecraft.player.getBoundingBox().inflate(8.0D))) {
                if (nearby.clientTraceLocalBlockPos(minecraft.player) != null) {
                    ship = nearby;
                    break;
                }
            }
        }
        if (ship == null) {
            return;
        }
        BlockPos localPos = ship.clientTraceLocalBlockPos(minecraft.player);
        if (localPos != null) {
            RpgNetworkBridge.sendToServer(new RequestWarshipMinePacket(ship.getId(), localPos));
        }
    }
}
