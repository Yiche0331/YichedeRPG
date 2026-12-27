package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.skills.SwordFlightSkill;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public record SyncSwordFlightPacket(UUID playerId, boolean active) implements CustomPacketPayload {
    public static final Type<SyncSwordFlightPacket> TYPE = new Type<>(ModNetworking.id("sync_sword_flight"));

    public static final StreamCodec<ByteBuf, SyncSwordFlightPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncSwordFlightPacket::playerId,
            ByteBufCodecs.BOOL, SyncSwordFlightPacket::active,
            SyncSwordFlightPacket::new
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

    private static SyncSwordFlightPacket packetFor(ServerPlayer player) {
        return new SyncSwordFlightPacket(player.getUUID(), SwordFlightSkill.isActive(player));
    }

    private static SyncSwordFlightPacket stopped(UUID playerId) {
        return new SyncSwordFlightPacket(playerId, false);
    }
}
