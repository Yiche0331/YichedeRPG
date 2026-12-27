package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.party.client.PartyClientData;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record SyncPartyMembershipPacket(
    Optional<UUID> partyId,
    Set<UUID> pendingInvites,
    boolean matching,
    int matchElapsedSeconds,
    int pendingRefund
) implements CustomPacketPayload {

    public SyncPartyMembershipPacket {
        pendingInvites = Set.copyOf(pendingInvites);
        matchElapsedSeconds = Math.clamp(matchElapsedSeconds, 0, 60);
        pendingRefund = Math.max(0, pendingRefund);
    }

    public static final Type<SyncPartyMembershipPacket> TYPE = new Type<>(ModNetworking.id("sync_party_membership"));

    public static final StreamCodec<ByteBuf, SyncPartyMembershipPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs::optional), SyncPartyMembershipPacket::partyId,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)), SyncPartyMembershipPacket::pendingInvites,
            ByteBufCodecs.BOOL, SyncPartyMembershipPacket::matching,
            ByteBufCodecs.VAR_INT, SyncPartyMembershipPacket::matchElapsedSeconds,
            ByteBufCodecs.VAR_INT, SyncPartyMembershipPacket::pendingRefund,
            SyncPartyMembershipPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncPartyMembershipPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            PartyClientData.update(packet.partyId().orElse(null), packet.pendingInvites(),
                    packet.matching(), packet.matchElapsedSeconds(), packet.pendingRefund());
        });
    }
}




