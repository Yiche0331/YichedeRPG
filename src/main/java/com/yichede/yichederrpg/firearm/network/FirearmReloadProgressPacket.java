package com.yichede.yichederrpg.firearm.network;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FirearmReloadProgressPacket(int totalTicks) implements CustomPacketPayload {
    public static final Type<FirearmReloadProgressPacket> TYPE =
            new Type<>(ModNetworking.id("firearm_reload_progress"));

    public static final StreamCodec<ByteBuf, FirearmReloadProgressPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            FirearmReloadProgressPacket::totalTicks,
            FirearmReloadProgressPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
