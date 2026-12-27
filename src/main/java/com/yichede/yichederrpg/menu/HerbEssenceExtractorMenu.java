package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.HerbEssenceExtractorBlockEntity;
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
public class HerbEssenceExtractorMenu extends AbstractContainerMenu {
    public static final int PLAYER_INVENTORY_START = HerbEssenceExtractorBlockEntity.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;
    private static final int PLAYER_INVENTORY_X = 17;
    private static final int PLAYER_INVENTORY_Y = 118;
    private static final int HOTBAR_Y = 176;

    private final Container container;
    private final ContainerData data;

    public HerbEssenceExtractorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(HerbEssenceExtractorBlockEntity.SLOT_COUNT),
                new SimpleContainerData(HerbEssenceExtractorBlockEntity.DATA_COUNT));
    }

    public HerbEssenceExtractorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.HERB_ESSENCE_EXTRACTOR.get(), id);
        checkContainerSize(container, HerbEssenceExtractorBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, HerbEssenceExtractorBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addInputSlots(container);
        addSlot(new OutputSlot(container, HerbEssenceExtractorBlockEntity.SLOT_OUTPUT, 159, 38));
        addSlot(new FuelSlot(container, HerbEssenceExtractorBlockEntity.SLOT_FUEL, 123, 63));
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 204, PLAYER_INVENTORY_Y);
        addDataSlots(data);
    }

    private void addInputSlots(Container container) {
        for (int i = 0; i < HerbEssenceExtractorBlockEntity.INPUT_COUNT; i++) {
            int x = 22 + (i % 3) * 18;
            int y = 37 + (i / 3) * 18;
            int slot = HerbEssenceExtractorBlockEntity.INPUT_START + i;
            addSlot(new Slot(container, slot, x, y, Slot.Section.INPUT) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return HerbEssenceExtractorBlockEntity.isExtractableHerb(stack);
                }
            });
        }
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
        return data.get(HerbEssenceExtractorBlockEntity.DATA_PROGRESS);
    }

    public int totalTicks() {
        return data.get(HerbEssenceExtractorBlockEntity.DATA_TOTAL);
    }

    public int status() {
        return data.get(HerbEssenceExtractorBlockEntity.DATA_STATUS);
    }

    public int fuelTicks() {
        return data.get(HerbEssenceExtractorBlockEntity.DATA_FUEL);
    }

    public int maxFuelTicks() {
        return data.get(HerbEssenceExtractorBlockEntity.DATA_MAX_FUEL);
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
            if (index == HerbEssenceExtractorBlockEntity.SLOT_OUTPUT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, result);
            } else if (index >= PLAYER_INVENTORY_START) {
                if (SpiritStoneItem.fuelTicks(stack) > 0) {
                    if (!moveItemStackTo(stack, HerbEssenceExtractorBlockEntity.SLOT_FUEL,
                            HerbEssenceExtractorBlockEntity.SLOT_FUEL + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (HerbEssenceExtractorBlockEntity.isExtractableHerb(stack)) {
                    if (!moveItemStackTo(stack, HerbEssenceExtractorBlockEntity.INPUT_START,
                            HerbEssenceExtractorBlockEntity.INPUT_START + HerbEssenceExtractorBlockEntity.INPUT_COUNT, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index < HOTBAR_START) {
                    if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                    return ItemStack.EMPTY;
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

    private static class OutputSlot extends Slot {
        OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.RESULT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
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
