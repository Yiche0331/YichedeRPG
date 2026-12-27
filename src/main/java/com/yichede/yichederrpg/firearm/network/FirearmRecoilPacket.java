package com.yichede.yichederrpg.firearm.network;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FirearmRecoilPacket(float pitch, float yaw) implements CustomPacketPayload {
    public static final Type<FirearmRecoilPacket> TYPE = new Type<>(ModNetworking.id("firearm_recoil"));

    public static final StreamCodec<ByteBuf, FirearmRecoilPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT,
            FirearmRecoilPacket::pitch,
            ByteBufCodecs.FLOAT,
            FirearmRecoilPacket::yaw,
            FirearmRecoilPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

}
