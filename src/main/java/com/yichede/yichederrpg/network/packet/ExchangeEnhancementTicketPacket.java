package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.menu.EnhancementTicketExchange;
import com.yichede.yichederrpg.menu.EnhancementTicketMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ExchangeEnhancementTicketPacket(int index) implements CustomPacketPayload {
    public static final Type<ExchangeEnhancementTicketPacket> TYPE = new Type<>(ModNetworking.id("exchange_enhancement_ticket"));

    public static final StreamCodec<FriendlyByteBuf, ExchangeEnhancementTicketPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public ExchangeEnhancementTicketPacket decode(FriendlyByteBuf buf) {
            return new ExchangeEnhancementTicketPacket(buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, ExchangeEnhancementTicketPacket packet) {
            buf.writeVarInt(packet.index());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ExchangeEnhancementTicketPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof EnhancementTicketMenu)) {
                return;
            }

            EnhancementTicketExchange exchange = EnhancementTicketExchange.byIndex(packet.index());
            if (exchange == null) {
                return;
            }
            if (exchange.requiredLevel() > 0 && player.experienceLevel < exchange.requiredLevel()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                        "message.yichederrpg.enhancement_ticket.level_required",
                        exchange.requiredLevel()
                ), true);
                return;
            }
            if (countTickets(player) < exchange.cost()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                        "message.yichederrpg.enhancement_ticket.not_enough",
                        exchange.cost()
                ), true);
                return;
            }

            ItemStack reward = exchange.createReward();
            if (!canFit(player.getInventory(), reward)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.enhancement_ticket.inventory_full"), true);
                return;
            }

            consumeTickets(player, exchange.cost());
            player.getInventory().add(reward);
            player.getInventory().setChanged();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.enhancement_ticket.exchanged",
                    exchange.displayName(),
                    exchange.count()
            ), true);
        });
    }

    private static int countTickets(ServerPlayer player) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(ModItems.ENHANCEMENT_TICKET.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void consumeTickets(ServerPlayer player, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!stack.is(ModItems.ENHANCEMENT_TICKET.get())) {
                continue;
            }
            int consumed = Math.min(remaining, stack.getCount());
            stack.shrink(consumed);
            remaining -= consumed;
            if (remaining <= 0) {
                return;
            }
        }
    }

    private static boolean canFit(Inventory inventory, ItemStack reward) {
        ItemStack remaining = reward.copy();
        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            if (stack.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(stack, remaining)) {
                int space = stack.getMaxStackSize() - stack.getCount();
                if (space > 0) {
                    remaining.shrink(space);
                    if (remaining.isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return remaining.isEmpty();
    }
}
