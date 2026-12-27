package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public final class StorageRingSorter {
    private StorageRingSorter() {
    }

    public static List<ItemStack> compactAndSort(
            List<ItemStack> source,
            int slotCount,
            Predicate<ItemStack> allowed,
            ToIntFunction<ItemStack> category
    ) {
        List<ItemStack> merged = new ArrayList<>(slotCount);
        for (ItemStack stack : source) {
            if (stack.isEmpty() || !allowed.test(stack)) {
                continue;
            }
            mergeInto(merged, stack.copy(), slotCount);
        }

        merged.sort(Comparator
                .comparingInt((ItemStack stack) -> category.applyAsInt(stack))
                .thenComparing(StorageRingSorter::registryKey)
                .thenComparing(stack -> stack.getComponents().toString()));

        List<ItemStack> result = new ArrayList<>(slotCount);
        for (int i = 0; i < slotCount; i++) {
            result.add(i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
        }
        return result;
    }

    private static void mergeInto(List<ItemStack> merged, ItemStack remaining, int slotCount) {
        for (ItemStack existing : merged) {
            if (remaining.isEmpty()) {
                return;
            }
            if (!ItemStack.isSameItemSameComponents(existing, remaining)) {
                continue;
            }
            int room = existing.getMaxStackSize() - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int moved = Math.min(room, remaining.getCount());
            existing.grow(moved);
            remaining.shrink(moved);
        }

        while (!remaining.isEmpty() && merged.size() < slotCount) {
            int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
            merged.add(remaining.copyWithCount(moved));
            remaining.shrink(moved);
        }
    }

    private static String registryKey(ItemStack stack) {
        return RpgRegistryBridge.itemId(stack.getItem()).toString();
    }
}
