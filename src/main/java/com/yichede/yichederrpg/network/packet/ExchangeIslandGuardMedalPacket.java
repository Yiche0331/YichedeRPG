package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.hubraid.HubRaidMedalExchange;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.npc.SupplyManagerAccess;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ExchangeIslandGuardMedalPacket(int offer) implements CustomPacketPayload {
    public static final Type<ExchangeIslandGuardMedalPacket> TYPE =
            new Type<>(ModNetworking.id("exchange_island_guard_medal"));

    public static final StreamCodec<FriendlyByteBuf, ExchangeIslandGuardMedalPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public ExchangeIslandGuardMedalPacket decode(FriendlyByteBuf buf) {
            return new ExchangeIslandGuardMedalPacket(buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, ExchangeIslandGuardMedalPacket packet) {
            buf.writeVarInt(packet.offer());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ExchangeIslandGuardMedalPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SupplyManagerAccess.isNear(player)) {
                RpgPlayerBridge.sendClientMessage(player, net.minecraft.network.chat.Component.translatable(
                        "message.yichederrpg.supply_manager_too_far"), false);
                return;
            }
            HubRaidMedalExchange.exchange(player, packet.offer());
        });
    }
}
