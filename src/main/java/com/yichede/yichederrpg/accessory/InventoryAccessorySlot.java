package com.yichede.yichederrpg.accessory;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class InventoryAccessorySlot extends Slot {

    private final int accessorySlot;

    public InventoryAccessorySlot(Container container, int accessorySlot) {
        super(container, accessorySlot, InventoryAccessorySlots.xForSlot(accessorySlot), InventoryAccessorySlots.yForSlot(accessorySlot), Slot.Section.EQUIPMENT);
        this.accessorySlot = accessorySlot;
    }

    public int getAccessorySlot() {
        return accessorySlot;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return this.container.canPlaceItem(accessorySlot, stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 1;
    }
}
