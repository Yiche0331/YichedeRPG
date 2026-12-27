package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.item.HerbStorageItem;
import com.yichede.yichederrpg.item.StorageRingSorter;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class HerbStorageContainer extends SimpleContainer implements StorageRingContainer {
    private final ItemStack storageStack;
    private boolean loading;
    private boolean sorting;

    public HerbStorageContainer(ItemStack storageStack) {
        super(HerbStorageItem.MAX_SLOT_COUNT);
        this.storageStack = storageStack;
        load();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < getUnlockedSlots() && HerbStorageItem.isAllowedItem(stack);
    }

    public int getTier() {
        return HerbStorageItem.getTier(storageStack);
    }

    public int getUnlockedSlots() {
        return HerbStorageItem.getSlotCount(storageStack);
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
        List<ItemStack> stored = RpgItemDataBridge.getOrDefault(storageStack, ModDataComponents.HERB_STORAGE_ITEMS, List.of());
        stored = StorageRingSorter.compactAndSort(stored, getContainerSize(), HerbStorageItem::isAllowedItem, HerbStorageItem::sortCategory);
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY;
            if (!stack.isEmpty() && !HerbStorageItem.isAllowedItem(stack)) {
                stack = ItemStack.EMPTY;
            }
            super.setItem(i, stack);
        }
        loading = false;
    }

    private void sortContainerContents() {
        sorting = true;
        try {
            List<ItemStack> current = new ArrayList<>(getContainerSize());
            for (int i = 0; i < getContainerSize(); i++) {
                current.add(getItem(i).copy());
            }
            List<ItemStack> sorted = StorageRingSorter.compactAndSort(current, getContainerSize(), HerbStorageItem::isAllowedItem, HerbStorageItem::sortCategory);
            for (int i = 0; i < getContainerSize(); i++) {
                super.setItem(i, sorted.get(i));
            }
        } finally {
            sorting = false;
        }
    }

    private void save() {
        List<ItemStack> stored = new ArrayList<>(getContainerSize());
        for (int i = 0; i < getContainerSize(); i++) {
            stored.add(getItem(i).copy());
        }
        RpgItemDataBridge.set(storageStack, ModDataComponents.HERB_STORAGE_ITEMS, stored);
    }
}
