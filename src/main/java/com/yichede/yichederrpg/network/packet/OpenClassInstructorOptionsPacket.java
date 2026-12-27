package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenClassInstructorOptionsPacket(String instructorClassId) implements CustomPacketPayload {
    public static final Type<OpenClassInstructorOptionsPacket> TYPE =
            new Type<>(ModNetworking.id("open_class_instructor_options"));

    public static final StreamCodec<ByteBuf, OpenClassInstructorOptionsPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, OpenClassInstructorOptionsPacket::instructorClassId,
            OpenClassInstructorOptionsPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
