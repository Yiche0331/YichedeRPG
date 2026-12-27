package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.item.QuiverItem;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class QuiverContainer extends SimpleContainer {
    private final ItemStack quiver;
    private boolean loading;

    public QuiverContainer(ItemStack quiver) {
        super(QuiverItem.SLOT_COUNT);
        this.quiver = quiver;
        load();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < getContainerSize() && QuiverItem.isAllowedItem(stack);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!loading) {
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
        List<ItemStack> stored = QuiverItem.normalizeStoredItems(quiver);
        for (int i = 0; i < getContainerSize(); i++) {
            super.setItem(i, i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY);
        }
        loading = false;
    }

    private void save() {
        List<ItemStack> stored = new ArrayList<>(getContainerSize());
        for (int i = 0; i < getContainerSize(); i++) {
            stored.add(getItem(i).copy());
        }
        QuiverItem.saveStoredItems(quiver, stored);
    }
}
