package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.SpiritPoolBlockEntity;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritPoolMenu extends AbstractContainerMenu {
    public static final int PLAYER_INVENTORY_START = SpiritPoolBlockEntity.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;

    private final Container container;
    private final ContainerData data;

    public SpiritPoolMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SpiritPoolBlockEntity.SLOT_COUNT),
                new SimpleContainerData(SpiritPoolBlockEntity.DATA_COUNT));
    }

    public SpiritPoolMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.SPIRIT_POOL.get(), id);
        checkContainerSize(container, SpiritPoolBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, SpiritPoolBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new FuelSlot(container, SpiritPoolBlockEntity.SLOT_INPUT, 31, 36));
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 204, 112);
        addDataSlots(data);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 112 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 170, Slot.Section.HOTBAR));
        }
    }

    private void addSpaceRingSidebar(Inventory inventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, left, top)) {
            addSlot(slot);
        }
    }

    public int liquid() {
        return data.get(SpiritPoolBlockEntity.DATA_LIQUID);
    }

    public int capacity() {
        return data.get(SpiritPoolBlockEntity.DATA_CAPACITY);
    }

    public int status() {
        return data.get(SpiritPoolBlockEntity.DATA_STATUS);
    }

    public int level() {
        return data.get(SpiritPoolBlockEntity.DATA_LEVEL);
    }

    public int sharedFuelCostPercent() {
        return data.get(SpiritPoolBlockEntity.DATA_SHARED_FUEL_COST_PERCENT);
    }

    public int cultivationCost() {
        return data.get(SpiritPoolBlockEntity.DATA_CULTIVATION_COST);
    }

    public int cultivationReward() {
        return data.get(SpiritPoolBlockEntity.DATA_CULTIVATION_REWARD);
    }

    public boolean surplusActive() {
        return data.get(SpiritPoolBlockEntity.DATA_SURPLUS_ACTIVE) > 0;
    }

    public int passiveGain() {
        return data.get(SpiritPoolBlockEntity.DATA_PASSIVE_GAIN);
    }

    public int upgradeMaterialType() {
        return data.get(SpiritPoolBlockEntity.DATA_UPGRADE_MATERIAL_TYPE);
    }

    public int upgradeMaterialProgress() {
        return data.get(SpiritPoolBlockEntity.DATA_UPGRADE_MATERIAL_PROGRESS);
    }

    public int upgradeMaterialRequired() {
        return data.get(SpiritPoolBlockEntity.DATA_UPGRADE_MATERIAL_REQUIRED);
    }

    public int totalInfused() {
        return data.get(SpiritPoolBlockEntity.DATA_TOTAL_INFUSED);
    }

    public int nextRequiredTotalInfused() {
        return data.get(SpiritPoolBlockEntity.DATA_NEXT_REQUIRED_TOTAL_INFUSED);
    }

    public int liquidWidth(int width) {
        int capacity = capacity();
        return capacity <= 0 ? 0 : Math.max(0, Math.min(width, liquid() * width / capacity));
    }

    public int liquidPercent() {
        int capacity = capacity();
        return capacity <= 0 ? 0 : Math.max(0, Math.min(100, liquid() * 100 / capacity));
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index == SpiritPoolBlockEntity.SLOT_INPUT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= PLAYER_INVENTORY_START) {
                if (SpiritStoneItem.fuelTicks(stack) > 0) {
                    if (!moveItemStackTo(stack, SpiritPoolBlockEntity.SLOT_INPUT, SpiritPoolBlockEntity.SLOT_INPUT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index < HOTBAR_START) {
                    if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return result;
    }

    private static class FuelSlot extends Slot {
        FuelSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.FUEL);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SpiritStoneItem.fuelTicks(stack) > 0;
        }
    }
}
