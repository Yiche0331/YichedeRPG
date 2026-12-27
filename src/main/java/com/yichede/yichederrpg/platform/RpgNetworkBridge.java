package com.yichede.yichederrpg.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;

public final class RpgNetworkBridge {
    private RpgNetworkBridge() {
    }

    public static <T extends CustomPacketPayload> void sendToPlayer(ServerPlayer player, T packet) {
        if (player == null || packet == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, packet);
    }

    public static <T extends CustomPacketPayload> void sendToTrackingAndSelf(Entity entity, T packet) {
        if (entity == null || packet == null) {
            return;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, packet);
    }

    public static <T extends CustomPacketPayload> void sendToNearby(ServerLevel level, Vec3 pos, double range, T packet) {
        sendToNearby(level, null, pos, range, packet);
    }

    public static <T extends CustomPacketPayload> void sendToNearby(ServerLevel level, ServerPlayer excludedPlayer,
                                                                    Vec3 pos, double range, T packet) {
        if (level == null || pos == null || packet == null) {
            return;
        }
        PacketDistributor.sendToPlayersNear(level, excludedPlayer, pos.x, pos.y, pos.z, range, packet);
    }

    public static <T extends CustomPacketPayload> void sendToServer(T packet) {
        if (packet == null) {
            return;
        }
        ClientPacketDistributor.sendToServer(packet);
    }
}
