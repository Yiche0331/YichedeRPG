package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class HubRaidMedalExchange {
    public static final int SPIRIT_TIDE_SHARDS = 0;
    public static final int BARRIER_DEW = 1;
    public static final int RIFT_CORE_FRAGMENT = 2;

    private HubRaidMedalExchange() {
    }

    public static int medalCost(int offer) {
        return switch (offer) {
            case SPIRIT_TIDE_SHARDS -> 4;
            case BARRIER_DEW -> 8;
            case RIFT_CORE_FRAGMENT -> 24;
            default -> 0;
        };
    }

    public static ItemStack reward(int offer) {
        return switch (offer) {
            case SPIRIT_TIDE_SHARDS -> new ItemStack(ModItems.SPIRIT_TIDE_SHARD.get(), 8);
            case BARRIER_DEW -> new ItemStack(ModItems.BARRIER_DEW.get(), 1);
            case RIFT_CORE_FRAGMENT -> new ItemStack(ModItems.RIFT_CORE_FRAGMENT.get(), 1);
            default -> ItemStack.EMPTY;
        };
    }

    public static int countMedals(Player player) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(ModItems.ISLAND_GUARD_MEDAL.get())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static boolean exchange(ServerPlayer player, int offer) {
        int cost = medalCost(offer);
        ItemStack reward = reward(offer);
        if (cost <= 0 || reward.isEmpty()) {
            return false;
        }
        int owned = countMedals(player);
        if (!player.isCreative() && owned < cost) {
            player.sendSystemMessage(Component.literal("守島勳印不足，需要 " + cost + " 枚，目前持有 " + owned + " 枚。")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!player.isCreative()) {
            removeMedals(player, cost);
        }
        PlayerRewardDelivery.giveOrDrop(player, reward);
        player.sendSystemMessage(Component.literal("已消耗 " + cost + " 枚守島勳印，兌換 "
                + reward.getHoverName().getString() + " x" + reward.getCount() + "。").withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static void removeMedals(Player player, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (remaining <= 0) {
                break;
            }
            if (!stack.is(ModItems.ISLAND_GUARD_MEDAL.get())) {
                continue;
            }
            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            remaining -= removed;
        }
        player.getInventory().setChanged();
    }
}
