package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.party.PartyService;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PartyCreatePacket() implements CustomPacketPayload {

    public static final Type<PartyCreatePacket> TYPE = new Type<>(ModNetworking.id("party_create"));
    public static final StreamCodec<ByteBuf, PartyCreatePacket> STREAM_CODEC = StreamCodec.unit(new PartyCreatePacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PartyCreatePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                PartyService.create(player);
            }
        });
    }
}




