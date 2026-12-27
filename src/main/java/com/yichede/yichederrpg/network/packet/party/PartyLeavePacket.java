package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.party.PartyService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PartyLeavePacket() implements CustomPacketPayload {

    public static final Type<PartyLeavePacket> TYPE = new Type<>(ModNetworking.id("party_leave"));
    public static final StreamCodec<ByteBuf, PartyLeavePacket> STREAM_CODEC = StreamCodec.unit(new PartyLeavePacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PartyLeavePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                PartyService.leave(player);
            }
        });
    }
}




