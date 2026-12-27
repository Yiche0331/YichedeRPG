package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.loot.LootFilterManager;
import com.yichede.yichederrpg.loot.LootFilterSettings;
import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SaveLootFilterPacket(
        boolean enabled,
        int minRarity,
        boolean keepMaterials,
        boolean keepTickets,
        boolean keepSkillItems,
        boolean keepFormulas
) implements CustomPacketPayload {
    public static final Type<SaveLootFilterPacket> TYPE = new Type<>(ModNetworking.id("save_loot_filter"));

    public static final StreamCodec<ByteBuf, SaveLootFilterPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            SaveLootFilterPacket::enabled,
            ByteBufCodecs.VAR_INT,
            SaveLootFilterPacket::minRarity,
            ByteBufCodecs.BOOL,
            SaveLootFilterPacket::keepMaterials,
            ByteBufCodecs.BOOL,
            SaveLootFilterPacket::keepTickets,
            ByteBufCodecs.BOOL,
            SaveLootFilterPacket::keepSkillItems,
            ByteBufCodecs.BOOL,
            SaveLootFilterPacket::keepFormulas,
            SaveLootFilterPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SaveLootFilterPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!LootFilterManager.hasFilterItem(player)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.loot_filter.missing_item"), true);
                return;
            }
            LootFilterManager.save(player, new LootFilterSettings(
                    packet.enabled(),
                    packet.minRarity(),
                    packet.keepMaterials(),
                    packet.keepTickets(),
                    packet.keepSkillItems(),
                    packet.keepFormulas()
            ));
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.loot_filter.saved"), true);
        });
    }
}
