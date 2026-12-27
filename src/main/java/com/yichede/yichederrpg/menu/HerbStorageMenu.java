package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.item.HerbStorageItem;
import com.yichede.yichederrpg.item.PillFormulaStorageItem;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class HerbStorageMenu extends AbstractContainerMenu {
    public static final int STORAGE_SLOT_COUNT = HerbStorageItem.MAX_SLOT_COUNT;
    public static final int STORAGE_ROWS = 6;
    private static final int STORAGE_KIND_HERB = 0;
    private static final int STORAGE_KIND_PILL_FORMULA = 1;
    private static final int PLAYER_INVENTORY_START = STORAGE_SLOT_COUNT;
    private static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    private static final int HOTBAR_START = PLAYER_INVENTORY_END;
    private static final int HOTBAR_END = HOTBAR_START + 9;

    private final Container storage;
    private final DataSlot tierData;
    private final DataSlot storageKindData;

    public HerbStorageMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(STORAGE_SLOT_COUNT));
    }

    public HerbStorageMenu(int id, Inventory playerInventory, Container storage) {
        super(ModMenuTypes.HERB_STORAGE.get(), id);
        checkContainerSize(storage, STORAGE_SLOT_COUNT);
        this.storage = storage;
        storage.startOpen(playerInventory.player);
        this.tierData = addDataSlot(new DataSlot() {
            private int value = storage instanceof StorageRingContainer ring ? ring.getTier() : 0;

            @Override
            public int get() {
                return storage instanceof StorageRingContainer ring ? ring.getTier() : value;
            }

            @Override
            public void set(int value) {
                this.value = HerbStorageItem.clampTier(value);
            }
        });
        this.storageKindData = addDataSlot(new DataSlot() {
            private int value = storage instanceof PillFormulaStorageContainer ? STORAGE_KIND_PILL_FORMULA : STORAGE_KIND_HERB;

            @Override
            public int get() {
                return storage instanceof PillFormulaStorageContainer ? STORAGE_KIND_PILL_FORMULA : value;
            }

            @Override
            public void set(int value) {
                this.value = value == STORAGE_KIND_PILL_FORMULA ? STORAGE_KIND_PILL_FORMULA : STORAGE_KIND_HERB;
            }
        });

        for (int row = 0; row < STORAGE_ROWS; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9;
                addSlot(new HerbSlot(storage, index, 8 + col * 18, 18 + row * 18));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18, Slot.Section.INVENTORY));
            }
        }

        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 198, Slot.Section.HOTBAR));
        }

        addSpaceRingSidebar(playerInventory, 184, 18);
    }

    private void addSpaceRingSidebar(Inventory playerInventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(playerInventory.player, left, top)) {
            addSlot(slot);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            original = stack.copy();
            if (index < STORAGE_SLOT_COUNT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!isAllowedItemForStorage(stack)
                        || !moveItemStackTo(stack, 0, getUnlockedSlots(), false)) {
                    return ItemStack.EMPTY;
                }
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
        return storage.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        storage.stopOpen(player);
    }

    public int getTier() {
        return HerbStorageItem.clampTier(tierData.get());
    }

    public int getUnlockedSlots() {
        if (storage instanceof StorageRingContainer ring) {
            return ring.getUnlockedSlots();
        }
        return HerbStorageItem.getSlotCountForTier(getTier());
    }

    private boolean isAllowedItemForStorage(ItemStack stack) {
        if (storage instanceof StorageRingContainer) {
            return storage.canPlaceItem(0, stack);
        }
        return storageKindData.get() == STORAGE_KIND_PILL_FORMULA
                ? PillFormulaStorageItem.isAllowedItem(stack)
                : HerbStorageItem.isAllowedItem(stack);
    }

    private static class HerbSlot extends Slot {
        private HerbSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(getContainerSlot(), stack);
        }
    }
}
