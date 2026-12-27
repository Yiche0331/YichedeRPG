package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.npc.SupplyManagerAccess;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.worldevent.WorldBossEquipmentHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ExchangeWorldBossEquipmentPacket(int offer) implements CustomPacketPayload {
    public static final Type<ExchangeWorldBossEquipmentPacket> TYPE =
            new Type<>(ModNetworking.id("exchange_world_boss_equipment"));

    public static final StreamCodec<FriendlyByteBuf, ExchangeWorldBossEquipmentPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public ExchangeWorldBossEquipmentPacket decode(FriendlyByteBuf buf) {
            return new ExchangeWorldBossEquipmentPacket(buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, ExchangeWorldBossEquipmentPacket packet) {
            buf.writeVarInt(packet.offer());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ExchangeWorldBossEquipmentPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!SupplyManagerAccess.isNear(player)) {
                RpgPlayerBridge.sendClientMessage(player, net.minecraft.network.chat.Component.translatable(
                        "message.yichederrpg.supply_manager_too_far"), false);
                return;
            }
            WorldBossEquipmentHelper.exchange(player, packet.offer());
        });
    }
}
