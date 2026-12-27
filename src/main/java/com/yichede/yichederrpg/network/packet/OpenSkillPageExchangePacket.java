package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenSkillPageExchangePacket(String instructorClassId) implements CustomPacketPayload {
    public static final Type<OpenSkillPageExchangePacket> TYPE = new Type<>(ModNetworking.id("open_skill_page_exchange"));

    public static final StreamCodec<ByteBuf, OpenSkillPageExchangePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, OpenSkillPageExchangePacket::instructorClassId,
            OpenSkillPageExchangePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
