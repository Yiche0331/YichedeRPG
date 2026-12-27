package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenSupplyManagerPacket() implements CustomPacketPayload {
    public static final Type<OpenSupplyManagerPacket> TYPE =
            new Type<>(ModNetworking.id("open_supply_manager"));

    public static final StreamCodec<FriendlyByteBuf, OpenSupplyManagerPacket> STREAM_CODEC =
            CustomPacketPayload.codec((payload, buffer) -> {}, buffer -> new OpenSupplyManagerPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
