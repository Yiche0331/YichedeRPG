package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.party.PartyService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PartyMatchPacket() implements CustomPacketPayload {

    public static final Type<PartyMatchPacket> TYPE = new Type<>(ModNetworking.id("party_match"));
    public static final StreamCodec<ByteBuf, PartyMatchPacket> STREAM_CODEC = StreamCodec.unit(new PartyMatchPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PartyMatchPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                PartyService.match(player);
            }
        });
    }
}




