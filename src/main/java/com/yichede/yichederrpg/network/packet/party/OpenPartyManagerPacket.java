package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record OpenPartyManagerPacket() implements CustomPacketPayload {

    public static final Type<OpenPartyManagerPacket> TYPE = new Type<>(ModNetworking.id("open_party_manager"));
    public static final StreamCodec<ByteBuf, OpenPartyManagerPacket> STREAM_CODEC = StreamCodec.unit(new OpenPartyManagerPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

}




