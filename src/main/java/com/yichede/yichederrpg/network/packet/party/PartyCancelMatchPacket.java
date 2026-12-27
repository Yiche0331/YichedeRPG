package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.party.PartyMatchManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PartyCancelMatchPacket() implements CustomPacketPayload {

    public static final Type<PartyCancelMatchPacket> TYPE = new Type<>(ModNetworking.id("party_cancel_match"));
    public static final StreamCodec<ByteBuf, PartyCancelMatchPacket> STREAM_CODEC = StreamCodec.unit(new PartyCancelMatchPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PartyCancelMatchPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                PartyMatchManager.removePlayer(player);
            }
        });
    }
}




