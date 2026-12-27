package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.accessory.AccessoryLightHelper;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public record SyncAccessoryLightPacket(UUID playerId, int luminance) implements CustomPacketPayload {

    public static final Type<SyncAccessoryLightPacket> TYPE = new Type<>(ModNetworking.id("sync_accessory_light"));

    public static final StreamCodec<ByteBuf, SyncAccessoryLightPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncAccessoryLightPacket::playerId,
            ByteBufCodecs.VAR_INT, SyncAccessoryLightPacket::luminance,
            SyncAccessoryLightPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sync(ServerPlayer player) {
        RpgNetworkBridge.sendToPlayer(player, packetFor(player));
    }

    public static void syncTrackingAndSelf(ServerPlayer player) {
        RpgNetworkBridge.sendToTrackingAndSelf(player, packetFor(player));
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
        RpgNetworkBridge.sendToPlayer(viewer, packetFor(target));
    }

    public static void clearFor(ServerPlayer viewer, UUID targetId) {
        RpgNetworkBridge.sendToPlayer(viewer, new SyncAccessoryLightPacket(targetId, 0));
    }

    private static SyncAccessoryLightPacket packetFor(ServerPlayer player) {
        return new SyncAccessoryLightPacket(player.getUUID(), AccessoryLightHelper.getLanternLuminance(player));
    }
}
