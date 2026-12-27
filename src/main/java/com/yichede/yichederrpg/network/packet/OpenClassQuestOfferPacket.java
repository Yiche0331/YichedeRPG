package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenClassQuestOfferPacket(String classId, int currentLevel, int requiredLevel) implements CustomPacketPayload {
    public static final Type<OpenClassQuestOfferPacket> TYPE = new Type<>(ModNetworking.id("open_class_quest_offer"));

    public static final StreamCodec<ByteBuf, OpenClassQuestOfferPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, OpenClassQuestOfferPacket::classId,
            ByteBufCodecs.INT, OpenClassQuestOfferPacket::currentLevel,
            ByteBufCodecs.INT, OpenClassQuestOfferPacket::requiredLevel,
            OpenClassQuestOfferPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
