package com.yichede.yichederrpg.storage;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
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
public class PsynergyCompressorMenu extends AbstractContainerMenu {
    public static final int PLAYER_INVENTORY_START = PsynergyCompressorBlockEntity.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;
    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 122;
    private static final int HOTBAR_Y = 180;

    private final Container container;
    private final ContainerData data;

    public PsynergyCompressorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PsynergyCompressorBlockEntity.SLOT_COUNT),
                new SimpleContainerData(PsynergyCompressorBlockEntity.DATA_COUNT));
    }

    public PsynergyCompressorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.PSYNERGY_COMPRESSOR.get(), id);
        checkContainerSize(container, PsynergyCompressorBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, PsynergyCompressorBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new TemplateSlot(container, PsynergyCompressorBlockEntity.SLOT_TEMPLATE, 23, 51));
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 4; column++) {
                int slot = PsynergyCompressorBlockEntity.SLOT_MATERIAL_START + column + row * 4;
                addSlot(new MaterialSlot(container, slot, 58 + column * 18, 42 + row * 18));
            }
        }
        addSlot(new OutputSlot(container, PsynergyCompressorBlockEntity.SLOT_OUTPUT, 174, 51));
        addSlot(new FuelSlot(container, PsynergyCompressorBlockEntity.SLOT_FUEL, 23, 87));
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
        return data.get(PsynergyCompressorBlockEntity.DATA_PROGRESS);
    }

    public int totalTicks() {
        return data.get(PsynergyCompressorBlockEntity.DATA_TOTAL);
    }

    public int status() {
        return data.get(PsynergyCompressorBlockEntity.DATA_STATUS);
    }

    public int progressWidth(int width) {
        int total = totalTicks();
        return total <= 0 ? 0 : Math.min(width, progress() * width / total);
    }

    public int fuelTicks() {
        return data.get(PsynergyCompressorBlockEntity.DATA_FUEL);
    }

    public int maxFuelTicks() {
        return data.get(PsynergyCompressorBlockEntity.DATA_MAX_FUEL);
    }

    public int fuelHeight(int height) {
        int maxFuel = maxFuelTicks();
        return maxFuel <= 0 ? 0 : Math.max(0, Math.min(height, fuelTicks() * height / maxFuel));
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
            if (index == PsynergyCompressorBlockEntity.SLOT_OUTPUT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, result);
            } else if (index >= PLAYER_INVENTORY_START) {
                if (PsynergyCompressorBlockEntity.isTemplate(stack)) {
                    if (!moveItemStackTo(stack, PsynergyCompressorBlockEntity.SLOT_TEMPLATE,
                            PsynergyCompressorBlockEntity.SLOT_TEMPLATE + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (PsynergyCompressorBlockEntity.isFuel(stack)) {
                    if (!moveItemStackTo(stack, PsynergyCompressorBlockEntity.SLOT_FUEL,
                            PsynergyCompressorBlockEntity.SLOT_FUEL + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, PsynergyCompressorBlockEntity.SLOT_MATERIAL_START,
                        PsynergyCompressorBlockEntity.SLOT_OUTPUT, false)) {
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

    private static class TemplateSlot extends Slot {
        TemplateSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return PsynergyCompressorBlockEntity.isTemplate(stack);
        }
    }

    private static class MaterialSlot extends Slot {
        MaterialSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.SECOND_INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !PsynergyCompressorBlockEntity.isTemplate(stack)
                    && !PsynergyCompressorBlockEntity.isFuel(stack);
        }
    }

    private static class FuelSlot extends Slot {
        FuelSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.FUEL);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return PsynergyCompressorBlockEntity.isFuel(stack);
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
