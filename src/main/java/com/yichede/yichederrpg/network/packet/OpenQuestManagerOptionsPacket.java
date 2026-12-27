package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenQuestManagerOptionsPacket() implements CustomPacketPayload {
    public static final Type<OpenQuestManagerOptionsPacket> TYPE =
            new Type<>(ModNetworking.id("open_quest_manager_options"));

    public static final StreamCodec<FriendlyByteBuf, OpenQuestManagerOptionsPacket> STREAM_CODEC =
            CustomPacketPayload.codec((payload, buffer) -> {}, buffer -> new OpenQuestManagerOptionsPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
