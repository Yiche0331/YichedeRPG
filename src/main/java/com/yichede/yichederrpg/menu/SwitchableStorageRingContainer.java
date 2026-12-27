package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.item.HerbStorageItem;
import com.yichede.yichederrpg.item.PillFormulaStorageItem;
import com.yichede.yichederrpg.item.StorageRingSorter;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

@SuppressWarnings({"null", "MissingNullability"})
public class SwitchableStorageRingContainer extends SimpleContainer implements StorageRingContainer {
    private final Inventory inventory;
    private final boolean herbRing;
    private boolean loading;
    private boolean sorting;
    private int selectedIndex = -1;
    private int currentInventorySlot = -1;

    public SwitchableStorageRingContainer(Inventory inventory, boolean herbRing) {
        super(HerbStorageItem.MAX_SLOT_COUNT);
        this.inventory = inventory;
        this.herbRing = herbRing;
        reloadFromInventory();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return hasRing() && slot >= 0 && slot < getUnlockedSlots() && allowedItem(stack);
    }

    @Override
    public int getTier() {
        ItemStack ring = currentRing();
        if (ring.isEmpty()) {
            return -1;
        }
        return herbRing ? HerbStorageItem.getTier(ring) : PillFormulaStorageItem.getTier(ring);
    }

    @Override
    public int getUnlockedSlots() {
        ItemStack ring = currentRing();
        if (ring.isEmpty()) {
            return 0;
        }
        return herbRing ? HerbStorageItem.getSlotCount(ring) : PillFormulaStorageItem.getSlotCount(ring);
    }

    public boolean hasRing() {
        return !currentRing().isEmpty();
    }

    public int ringCount() {
        return findRingSlots().size();
    }

    public int selectedIndex() {
        return hasRing() ? selectedIndex : -1;
    }

    public void switchRing(int direction) {
        List<Integer> rings = findRingSlots();
        if (rings.isEmpty()) {
            selectedIndex = -1;
            currentInventorySlot = -1;
            clearContainer();
            return;
        }

        save();
        int current = selectedIndex < 0 ? 0 : selectedIndex;
        int next = Math.floorMod(current + Integer.signum(direction), rings.size());
        selectedIndex = next;
        currentInventorySlot = rings.get(next);
        load();
    }

    public void reloadFromInventory() {
        List<Integer> rings = findRingSlots();
        if (rings.isEmpty()) {
            selectedIndex = -1;
            currentInventorySlot = -1;
            clearContainer();
            return;
        }
        if (selectedIndex < 0 || selectedIndex >= rings.size()) {
            selectedIndex = 0;
        }
        currentInventorySlot = rings.get(selectedIndex);
        load();
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!loading && !sorting) {
            sortContainerContents();
            save();
        }
    }

    @Override
    public void stopOpen(ContainerUser containerUser) {
        super.stopOpen(containerUser);
        save();
    }

    private void load() {
        loading = true;
        try {
            List<ItemStack> stored = RpgItemDataBridge.getOrDefault(currentRing(), component(), List.of());
            List<ItemStack> sorted = StorageRingSorter.compactAndSort(stored, getContainerSize(), this::allowedItem, category());
            for (int i = 0; i < getContainerSize(); i++) {
                super.setItem(i, sorted.get(i));
            }
        } finally {
            loading = false;
        }
    }

    private void save() {
        ItemStack ring = currentRing();
        if (ring.isEmpty()) {
            return;
        }
        List<ItemStack> stored = new ArrayList<>(getContainerSize());
        for (int i = 0; i < getContainerSize(); i++) {
            stored.add(getItem(i).copy());
        }
        RpgItemDataBridge.set(ring, component(), StorageRingSorter.compactAndSort(stored, getContainerSize(), this::allowedItem, category()));
    }

    private void sortContainerContents() {
        sorting = true;
        try {
            List<ItemStack> current = new ArrayList<>(getContainerSize());
            for (int i = 0; i < getContainerSize(); i++) {
                current.add(getItem(i).copy());
            }
            List<ItemStack> sorted = StorageRingSorter.compactAndSort(current, getContainerSize(), this::allowedItem, category());
            for (int i = 0; i < getContainerSize(); i++) {
                super.setItem(i, sorted.get(i));
            }
        } finally {
            sorting = false;
        }
    }

    private void clearContainer() {
        loading = true;
        try {
            for (int i = 0; i < getContainerSize(); i++) {
                super.setItem(i, ItemStack.EMPTY);
            }
        } finally {
            loading = false;
        }
    }

    private ItemStack currentRing() {
        if (currentInventorySlot < 0 || currentInventorySlot >= inventory.getContainerSize()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = inventory.getItem(currentInventorySlot);
        return ringItem(stack) ? stack : ItemStack.EMPTY;
    }

    private List<Integer> findRingSlots() {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (ringItem(inventory.getItem(i))) {
                slots.add(i);
            }
        }
        return slots;
    }

    private boolean ringItem(ItemStack stack) {
        return herbRing ? stack.is(ModItems.SPIRIT_HERB_RING.get()) : stack.is(ModItems.ALCHEMY_STORAGE_RING.get());
    }

    private boolean allowedItem(ItemStack stack) {
        return herbRing ? HerbStorageItem.isAllowedItem(stack) : PillFormulaStorageItem.isAllowedItem(stack);
    }

    private DataComponentType<List<ItemStack>> component() {
        return herbRing
                ? RpgItemDataBridge.type(ModDataComponents.HERB_STORAGE_ITEMS)
                : RpgItemDataBridge.type(ModDataComponents.PILL_FORMULA_STORAGE_ITEMS);
    }

    private ToIntFunction<ItemStack> category() {
        return herbRing ? HerbStorageItem::sortCategory : PillFormulaStorageItem::sortCategory;
    }
}
