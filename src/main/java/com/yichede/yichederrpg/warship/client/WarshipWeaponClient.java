package com.yichede.yichederrpg.warship.client;

import com.yichede.yichederrpg.client.RpgClientBridge;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipWeaponMountEntity;
import com.yichede.yichederrpg.warship.network.RequestWarshipWeaponControlPacket;
import net.minecraft.client.Minecraft;

public final class WarshipWeaponClient {
    private static boolean attackHeld;
    private static boolean useHeld;

    private WarshipWeaponClient() {
    }

    public static void clientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || RpgClientBridge.hasScreen()) {
            attackHeld = false;
            useHeld = false;
            return;
        }
        boolean attack = minecraft.options.keyAttack.isDown();
        boolean use = minecraft.options.keyUse.isDown();
        boolean firePressed = attack && !attackHeld;
        boolean lockPressed = use && !useHeld;
        attackHeld = attack;
        useHeld = use;

        if (minecraft.player.getVehicle() instanceof WarshipWeaponMountEntity) {
            RpgNetworkBridge.sendToServer(new RequestWarshipWeaponControlPacket(
                    minecraft.player.getYRot(), minecraft.player.getXRot(), firePressed, lockPressed));
        } else if (minecraft.player.getVehicle() instanceof SpiritWarshipEntity && (firePressed || lockPressed)) {
            RpgNetworkBridge.sendToServer(new RequestWarshipWeaponControlPacket(
                    minecraft.player.getYRot(), minecraft.player.getXRot(), firePressed, lockPressed));
        }
    }
}
