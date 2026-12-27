package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.SpiritEnergyFurnaceBlockEntity;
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
public class SpiritEnergyFurnaceMenu extends AbstractContainerMenu {
    public static final int PLAYER_INVENTORY_START = SpiritEnergyFurnaceBlockEntity.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;
    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 122;
    private static final int HOTBAR_Y = 180;

    private final Container container;
    private final ContainerData data;

    public SpiritEnergyFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SpiritEnergyFurnaceBlockEntity.SLOT_COUNT),
                new SimpleContainerData(SpiritEnergyFurnaceBlockEntity.DATA_COUNT));
    }

    public SpiritEnergyFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.SPIRIT_ENERGY_FURNACE.get(), id);
        checkContainerSize(container, SpiritEnergyFurnaceBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, SpiritEnergyFurnaceBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new InputSlot(container, SpiritEnergyFurnaceBlockEntity.SLOT_INPUT, 59, 36));
        addSlot(new FuelSlot(container, SpiritEnergyFurnaceBlockEntity.SLOT_FUEL, 59, 69));
        addSlot(new OutputSlot(container, SpiritEnergyFurnaceBlockEntity.SLOT_OUTPUT, 162, 51));
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 240, PLAYER_INVENTORY_Y);
        addDataSlots(data);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                        PLAYER_INVENTORY_X + column * 18, PLAYER_INVENTORY_Y + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, PLAYER_INVENTORY_X + column * 18, HOTBAR_Y, Slot.Section.HOTBAR));
        }
    }

    private void addSpaceRingSidebar(Inventory inventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, left, top)) {
            addSlot(slot);
        }
    }

    public int progress() {
        return data.get(SpiritEnergyFurnaceBlockEntity.DATA_PROGRESS);
    }

    public int totalTicks() {
        return data.get(SpiritEnergyFurnaceBlockEntity.DATA_TOTAL);
    }

    public int status() {
        return data.get(SpiritEnergyFurnaceBlockEntity.DATA_STATUS);
    }

    public int fuelTicks() {
        return data.get(SpiritEnergyFurnaceBlockEntity.DATA_FUEL);
    }

    public int maxFuelTicks() {
        return data.get(SpiritEnergyFurnaceBlockEntity.DATA_MAX_FUEL);
    }

    public int progressWidth(int width) {
        int total = totalTicks();
        return total <= 0 ? 0 : Math.min(width, progress() * width / total);
    }

    public int fuelWidth(int width) {
        int maxFuel = maxFuelTicks();
        return maxFuel <= 0 ? 0 : Math.max(0, Math.min(width, fuelTicks() * width / maxFuel));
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
            if (index == SpiritEnergyFurnaceBlockEntity.SLOT_OUTPUT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, result);
            } else if (index >= PLAYER_INVENTORY_START) {
                if (SpiritEnergyFurnaceBlockEntity.isFuel(stack)) {
                    if (!moveItemStackTo(stack, SpiritEnergyFurnaceBlockEntity.SLOT_FUEL,
                            SpiritEnergyFurnaceBlockEntity.SLOT_FUEL + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, SpiritEnergyFurnaceBlockEntity.SLOT_INPUT,
                        SpiritEnergyFurnaceBlockEntity.SLOT_INPUT + 1, false)) {
                    if (index < HOTBAR_START) {
                        if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                        return ItemStack.EMPTY;
                    }
                }
            } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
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

    private static class InputSlot extends Slot {
        InputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !SpiritEnergyFurnaceBlockEntity.isFuel(stack);
        }
    }

    private static class FuelSlot extends Slot {
        FuelSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.FUEL);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SpiritEnergyFurnaceBlockEntity.isFuel(stack);
        }
    }

    private static class OutputSlot extends Slot {
        OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.RESULT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
