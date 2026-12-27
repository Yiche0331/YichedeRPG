package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.accessory.AccessoryContainer;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class SpaceRingAutoInsert {
    private SpaceRingAutoInsert() {
    }

    public static boolean tryInsert(Player player, ItemStack source) {
        if (player == null || source.isEmpty() || player.level().isClientSide() || !SpaceRingItem.isAllowedItem(source)) {
            return false;
        }

        ItemStack ring = equippedRing(player);
        if (ring.isEmpty()) {
            return false;
        }

        int before = source.getCount();
        List<ItemStack> stored = SpaceRingItem.normalizeStoredItems(ring);
        int unlocked = SpaceRingItem.getSlotCount(ring);

        for (int i = 0; i < unlocked && !source.isEmpty(); i++) {
            ItemStack existing = stored.get(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, source)) {
                continue;
            }
            int room = existing.getMaxStackSize() - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int moved = Math.min(room, source.getCount());
            existing.grow(moved);
            source.shrink(moved);
        }

        for (int i = 0; i < unlocked && !source.isEmpty(); i++) {
            if (!stored.get(i).isEmpty()) {
                continue;
            }
            int moved = Math.min(source.getCount(), source.getMaxStackSize());
            stored.set(i, source.copyWithCount(moved));
            source.shrink(moved);
        }

        if (source.getCount() < before) {
            RpgItemDataBridge.set(ring, ModDataComponents.SPACE_RING_ITEMS, stored);
            player.getInventory().setChanged();
            if (player instanceof ServerPlayer serverPlayer) {
                SyncAccessoriesPacket.sync(serverPlayer);
                serverPlayer.containerMenu.broadcastChanges();
            }
            return true;
        }
        return false;
    }

    private static ItemStack equippedRing(Player player) {
        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);
        ItemStack ring = accessories.getItem(AccessoryContainer.SLOT_RING);
        return ring.is(ModItems.SPACE_RING.get()) ? ring : ItemStack.EMPTY;
    }
}
