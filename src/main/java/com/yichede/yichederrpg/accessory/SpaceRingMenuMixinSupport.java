package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.mixin.AbstractContainerMenuAccessor;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

public final class SpaceRingMenuMixinSupport {
    private SpaceRingMenuMixinSupport() {
    }

    public static void addDefaultSlots(AbstractContainerMenu menu, Inventory inventory) {
        addSlots(menu, inventory, SpaceRingMenuSlots.DEFAULT_START_X, SpaceRingMenuSlots.DEFAULT_START_Y);
    }

    public static void addSlots(AbstractContainerMenu menu, Container inventory, int startX, int startY) {
        if (inventory instanceof Inventory playerInventory) {
            addSlots(menu, playerInventory, startX, startY);
        }
    }

    public static void addSlots(AbstractContainerMenu menu, Inventory inventory, int startX, int startY) {
        if (hasSpaceRingSlots(menu)) {
            return;
        }
        if (inventory.player instanceof ServerPlayer serverPlayer) {
            SyncAccessoriesPacket.sync(serverPlayer);
        }
        AbstractContainerMenuAccessor accessor = (AbstractContainerMenuAccessor) menu;
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, startX, startY)) {
            accessor.yichederrpg$addSlot(slot);
        }
    }

    public static boolean isSpaceRingSlot(AbstractContainerMenu menu, int index) {
        return index >= 0 && index < menu.slots.size() && menu.slots.get(index) instanceof InventorySpaceRingSlot;
    }

    private static boolean hasSpaceRingSlots(AbstractContainerMenu menu) {
        for (Slot slot : menu.slots) {
            if (slot instanceof InventorySpaceRingSlot) {
                return true;
            }
        }
        return false;
    }
}
