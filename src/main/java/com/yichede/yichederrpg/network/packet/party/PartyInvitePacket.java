package com.yichede.yichederrpg.network.packet.party;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.party.PartyService;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record PartyInvitePacket(UUID target) implements CustomPacketPayload {

    public static final Type<PartyInvitePacket> TYPE = new Type<>(ModNetworking.id("party_invite"));
    public static final StreamCodec<ByteBuf, PartyInvitePacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, PartyInvitePacket::target,
            PartyInvitePacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PartyInvitePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ServerLevel level = (ServerLevel) player.level();
            ServerPlayer target = level.getServer().getPlayerList().getPlayer(packet.target());
            if (target == null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.party_target_offline"), false);
                return;
            }
            PartyService.invite(player, target);
        });
    }
}

