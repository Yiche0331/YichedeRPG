package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.party.client.PartyClientData;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.UUID;

public record SyncPartyMembersPacket(List<PartyClientData.MemberInfo> members) implements CustomPacketPayload {

    public static final Type<SyncPartyMembersPacket> TYPE = new Type<>(ModNetworking.id("sync_party_members"));

    public static final StreamCodec<ByteBuf, PartyClientData.MemberInfo> MEMBER_CODEC = new StreamCodec<>() {
        @Override
        public PartyClientData.MemberInfo decode(ByteBuf buf) {
            UUID uuid = UUIDUtil.STREAM_CODEC.decode(buf);
            String name = ByteBufCodecs.STRING_UTF8.decode(buf);
            float hp = ByteBufCodecs.FLOAT.decode(buf);
            float maxHp = ByteBufCodecs.FLOAT.decode(buf);
            String dimension = ByteBufCodecs.STRING_UTF8.decode(buf);
            int x = ByteBufCodecs.INT.decode(buf);
            int y = ByteBufCodecs.INT.decode(buf);
            int z = ByteBufCodecs.INT.decode(buf);
            int level = ByteBufCodecs.INT.decode(buf);
            return new PartyClientData.MemberInfo(uuid, name, hp, maxHp, dimension, x, y, z, level);
        }

        @Override
        public void encode(ByteBuf buf, PartyClientData.MemberInfo info) {
            UUIDUtil.STREAM_CODEC.encode(buf, info.uuid());
            ByteBufCodecs.STRING_UTF8.encode(buf, info.name());
            ByteBufCodecs.FLOAT.encode(buf, info.hp());
            ByteBufCodecs.FLOAT.encode(buf, info.maxHp());
            ByteBufCodecs.STRING_UTF8.encode(buf, info.dimension());
            ByteBufCodecs.INT.encode(buf, info.x());
            ByteBufCodecs.INT.encode(buf, info.y());
            ByteBufCodecs.INT.encode(buf, info.z());
            ByteBufCodecs.INT.encode(buf, info.level());
        }
    };

    public static final StreamCodec<ByteBuf, SyncPartyMembersPacket> STREAM_CODEC = StreamCodec.composite(
            MEMBER_CODEC.apply(ByteBufCodecs.list()), SyncPartyMembersPacket::members,
            SyncPartyMembersPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncPartyMembersPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            PartyClientData.updateMembers(packet.members());
        });
    }
}
