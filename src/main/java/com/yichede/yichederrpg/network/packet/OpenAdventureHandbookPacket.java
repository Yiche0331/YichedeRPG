package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenAdventureHandbookPacket() implements CustomPacketPayload {
    public static final Type<OpenAdventureHandbookPacket> TYPE =
            new Type<>(ModNetworking.id("open_adventure_handbook"));

    public static final StreamCodec<FriendlyByteBuf, OpenAdventureHandbookPacket> STREAM_CODEC =
            CustomPacketPayload.codec((payload, buffer) -> {}, buffer -> new OpenAdventureHandbookPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
