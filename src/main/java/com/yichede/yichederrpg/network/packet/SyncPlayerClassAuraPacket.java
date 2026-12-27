package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public record SyncPlayerClassAuraPacket(UUID playerId, String classId) implements CustomPacketPayload {
    public static final Type<SyncPlayerClassAuraPacket> TYPE = new Type<>(ModNetworking.id("sync_player_class_aura"));

    public static final StreamCodec<ByteBuf, SyncPlayerClassAuraPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncPlayerClassAuraPacket::playerId,
            ByteBufCodecs.STRING_UTF8, SyncPlayerClassAuraPacket::classId,
            SyncPlayerClassAuraPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void syncTrackingAndSelf(ServerPlayer player) {
        // Retired in 1.1.179. Keep the old public entry points inert for integration compatibility.
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer target) {
    }

    public static void clearFor(ServerPlayer viewer, UUID targetId) {
    }

}
