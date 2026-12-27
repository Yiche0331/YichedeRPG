package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class QuiverMenu extends AbstractContainerMenu {
    public static final int QUIVER_SLOT_COUNT = 18;
    public static final int QUIVER_ROWS = 2;
    private static final int PLAYER_INVENTORY_START = QUIVER_SLOT_COUNT;
    private static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    private static final int HOTBAR_START = PLAYER_INVENTORY_END;
    private static final int HOTBAR_END = HOTBAR_START + 9;

    private final Container quiver;

    public QuiverMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(QUIVER_SLOT_COUNT));
    }

    public QuiverMenu(int id, Inventory playerInventory, Container quiver) {
        super(ModMenuTypes.QUIVER.get(), id);
        checkContainerSize(quiver, QUIVER_SLOT_COUNT);
        this.quiver = quiver;
        quiver.startOpen(playerInventory.player);

        for (int row = 0; row < QUIVER_ROWS; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9;
                addSlot(new QuiverSlot(quiver, index, 8 + col * 18, 18 + row * 18));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 76 + row * 18, Slot.Section.INVENTORY));
            }
        }

        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 134, Slot.Section.HOTBAR));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            original = stack.copy();
            if (index < QUIVER_SLOT_COUNT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!quiver.canPlaceItem(0, stack) || !moveItemStackTo(stack, 0, QUIVER_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == original.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return quiver.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        quiver.stopOpen(player);
    }

    private static class QuiverSlot extends Slot {
        private QuiverSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(getContainerSlot(), stack);
        }
    }
}
