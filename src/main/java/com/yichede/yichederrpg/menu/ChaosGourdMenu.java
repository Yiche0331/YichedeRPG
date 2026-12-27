package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosGourdMenu extends AbstractContainerMenu {
    public static final int BUTTON_CONVERT = 0;
    public static final int INPUT_SLOT_COUNT = ChaosGourdContainer.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_START = INPUT_SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;

    private static final int INPUT_X = 17;
    private static final int INPUT_Y = 55;
    private static final int PLAYER_INVENTORY_X = 17;
    private static final int PLAYER_INVENTORY_Y = 136;
    private static final int HOTBAR_Y = 194;

    private final ChaosGourdContainer container;
    private final DataSlot nutrientsData;
    private final DataSlot capacityData;

    public ChaosGourdMenu(int id, Inventory inventory) {
        this(id, inventory, new ChaosGourdContainer(ItemStack.EMPTY));
    }

    public ChaosGourdMenu(int id, Inventory inventory, ChaosGourdContainer container) {
        super(ModMenuTypes.CHAOS_GOURD.get(), id);
        checkContainerSize(container, INPUT_SLOT_COUNT);
        this.container = container;
        container.startOpen(inventory.player);

        addInputSlots(container);
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 204, 136);
        this.nutrientsData = addDataSlot(new DataSlot() {
            private int value = container.storedNutrients();

            @Override
            public int get() {
                return container.capacity() > 0 ? container.storedNutrients() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        this.capacityData = addDataSlot(new DataSlot() {
            private int value = container.capacity();

            @Override
            public int get() {
                int capacity = container.capacity();
                return capacity > 0 ? capacity : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
    }

    private void addInputSlots(Container container) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int index = column + row * 9;
                addSlot(new NutrientSlot(container, index, INPUT_X + column * 18, INPUT_Y + row * 18));
            }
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

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_CONVERT) {
            return false;
        }

        int gained = container.convertAll();
        if (gained > 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_gourd.converted",
                    gained, nutrients(), capacity()).withStyle(ChatFormatting.GREEN), true);
        } else if (container.isFull()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_gourd.full",
                    nutrients(), capacity()).withStyle(ChatFormatting.AQUA), true);
        } else {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_gourd.no_input")
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.returnContents(player);
        container.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < INPUT_SLOT_COUNT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (ChaosGourdContainer.isConvertible(stack) && !container.isFull()) {
                if (!moveItemStackTo(stack, 0, INPUT_SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= PLAYER_INVENTORY_START && index < PLAYER_INVENTORY_END) {
                if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index >= HOTBAR_START && index < HOTBAR_END
                    && !moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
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

    public int nutrients() {
        return nutrientsData.get();
    }

    public int capacity() {
        return capacityData.get();
    }

    public int nutrientWidth(int width) {
        int capacity = capacity();
        return capacity <= 0 ? 0 : Math.max(0, Math.min(width, (int) ((long) nutrients() * width / capacity)));
    }

    public boolean canConvert() {
        int capacity = capacity();
        if (capacity > 0 && nutrients() >= capacity) {
            return false;
        }
        for (int i = 0; i < INPUT_SLOT_COUNT; i++) {
            if (ChaosGourdContainer.isConvertible(slots.get(i).getItem())) {
                return true;
            }
        }
        return false;
    }

    private static class NutrientSlot extends Slot {
        NutrientSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return container.canPlaceItem(getContainerSlot(), stack);
        }
    }
}
