package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.skills.ElementWingFlightSkill;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public record SyncElementWingFlightPacket(UUID playerId, String wingType) implements CustomPacketPayload {
    public static final Type<SyncElementWingFlightPacket> TYPE =
            new Type<>(ModNetworking.id("sync_element_wing_flight"));

    public static final StreamCodec<ByteBuf, SyncElementWingFlightPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncElementWingFlightPacket::playerId,
            ByteBufCodecs.STRING_UTF8, SyncElementWingFlightPacket::wingType,
            SyncElementWingFlightPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void syncTrackingAndSelf(ServerPlayer player) {
        RpgNetworkBridge.sendToTrackingAndSelf(player, packetFor(player));
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        RpgNetworkBridge.sendToPlayer(viewer, packetFor(target));
    }

    public static void stopTrackingAndSelf(ServerPlayer player) {
        RpgNetworkBridge.sendToTrackingAndSelf(player, stopped(player.getUUID()));
    }

    public static void clearFor(ServerPlayer viewer, UUID targetId) {
        RpgNetworkBridge.sendToPlayer(viewer, stopped(targetId));
    }

    private static SyncElementWingFlightPacket packetFor(ServerPlayer player) {
        return new SyncElementWingFlightPacket(player.getUUID(), ElementWingFlightSkill.activeWingId(player));
    }

    private static SyncElementWingFlightPacket stopped(UUID playerId) {
        return new SyncElementWingFlightPacket(playerId, "");
    }
}
