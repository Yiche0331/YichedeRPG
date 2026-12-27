package com.yichede.yichederrpg.accessory;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class InventorySpaceRingSlot extends Slot {
    private final SpaceRingInventory inventory;
    private final int spaceSlot;

    public InventorySpaceRingSlot(SpaceRingInventory inventory, int spaceSlot) {
        this(inventory, spaceSlot, SpaceRingMenuSlots.DEFAULT_START_X, SpaceRingMenuSlots.DEFAULT_START_Y);
    }

    public InventorySpaceRingSlot(SpaceRingInventory inventory, int spaceSlot, int startX, int startY) {
        super(inventory, spaceSlot,
                startX + (spaceSlot % SpaceRingMenuSlots.COLUMNS) * SpaceRingMenuSlots.SLOT_SIZE,
                startY + (spaceSlot / SpaceRingMenuSlots.COLUMNS) * SpaceRingMenuSlots.SLOT_SIZE, Slot.Section.CONTAINER);
        this.inventory = inventory;
        this.spaceSlot = spaceSlot;
    }

    public int getSpaceSlot() {
        return spaceSlot;
    }

    public boolean hasRing() {
        return inventory.hasRing();
    }

    public boolean isUnlocked() {
        return inventory.isSlotUnlocked(spaceSlot);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return inventory.canPlaceItem(spaceSlot, stack);
    }

    @Override
    public boolean mayPickup(Player player) {
        return hasRing() && (isUnlocked() || hasItem());
    }

    @Override
    public boolean isActive() {
        return hasRing() && SpaceRingSidebarState.isExpanded();
    }
}
