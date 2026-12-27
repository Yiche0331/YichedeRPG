package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.party.PartyService;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record PartyAcceptPacket(UUID partyId) implements CustomPacketPayload {

    public static final Type<PartyAcceptPacket> TYPE = new Type<>(ModNetworking.id("party_accept"));
    public static final StreamCodec<ByteBuf, PartyAcceptPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, PartyAcceptPacket::partyId,
            PartyAcceptPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PartyAcceptPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                PartyService.acceptInvite(player, packet.partyId());
            }
        });
    }
}

