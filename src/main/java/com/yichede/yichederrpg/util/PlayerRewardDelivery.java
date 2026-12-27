package com.yichede.yichederrpg.util;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class PlayerRewardDelivery {
    private PlayerRewardDelivery() {
    }

    /**
     * Inserts as much of the reward as possible and drops every remaining item at the player.
     * This deliberately avoids Inventory#add because creative inventories discard an uninserted
     * stack and a partial insertion still returns true in Minecraft 26.2.
     *
     * @return true when some or all of the reward had to be dropped.
     */
    public static boolean giveOrDrop(Player player, ItemStack reward) {
        if (reward.isEmpty()) {
            return false;
        }

        ItemStack remaining = reward.copy();
        insertIntoInventory(player, remaining);
        boolean droppedOverflow = !remaining.isEmpty();
        if (droppedOverflow) {
            dropAtPlayer(player, remaining);
        }
        player.getInventory().setChanged();
        return droppedOverflow;
    }

    private static void insertIntoInventory(Player player, ItemStack remaining) {
        NonNullList<ItemStack> items = player.getInventory().getNonEquipmentItems();
        for (ItemStack existing : items) {
            if (remaining.isEmpty()) {
                return;
            }
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining)) {
                continue;
            }

            int maxStackSize = Math.min(existing.getMaxStackSize(), remaining.getMaxStackSize());
            int moved = Math.min(maxStackSize - existing.getCount(), remaining.getCount());
            if (moved > 0) {
                existing.grow(moved);
                existing.setPopTime(5);
                remaining.shrink(moved);
            }
        }

        for (int slot = 0; slot < items.size() && !remaining.isEmpty(); slot++) {
            if (!items.get(slot).isEmpty()) {
                continue;
            }
            int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
            ItemStack inserted = remaining.copyWithCount(moved);
            inserted.setPopTime(5);
            items.set(slot, inserted);
            remaining.shrink(moved);
        }
    }

    private static void dropAtPlayer(Player player, ItemStack remaining) {
        ItemStack overflow = remaining.copyAndClear();
        if (player.drop(overflow.copy(), false, net.minecraft.util.Prediction.SERVER_ONLY) != null) {
            return;
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            ItemEntity fallback = new ItemEntity(serverLevel, player.getX(), player.getY() + 0.25D,
                    player.getZ(), overflow);
            fallback.setDefaultPickUpDelay();
            fallback.setTarget(player.getUUID());
            serverLevel.addFreshEntity(fallback);
        }
    }
}
