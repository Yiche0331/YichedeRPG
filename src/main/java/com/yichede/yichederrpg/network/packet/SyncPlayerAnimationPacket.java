package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

public record SyncPlayerAnimationPacket(UUID playerId,
                                        String animationId,
                                        int durationTicks,
                                        int priority) implements CustomPacketPayload {
    public static final Type<SyncPlayerAnimationPacket> TYPE = new Type<>(ModNetworking.id("sync_player_animation"));

    public static final StreamCodec<ByteBuf, SyncPlayerAnimationPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncPlayerAnimationPacket::playerId,
            ByteBufCodecs.STRING_UTF8, SyncPlayerAnimationPacket::animationId,
            ByteBufCodecs.VAR_INT, SyncPlayerAnimationPacket::durationTicks,
            ByteBufCodecs.VAR_INT, SyncPlayerAnimationPacket::priority,
            SyncPlayerAnimationPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
