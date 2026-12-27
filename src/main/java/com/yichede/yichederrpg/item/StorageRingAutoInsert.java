package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class StorageRingAutoInsert {
    private StorageRingAutoInsert() {
    }

    public static boolean tryInsert(Player player, ItemStack stack) {
        if (player == null || stack.isEmpty() || player.level().isClientSide()) {
            return false;
        }

        int before = stack.getCount();
        if (HerbStorageItem.isAllowedItem(stack)) {
            insertIntoMatchingRings(
                    player,
                    stack,
                    ring -> ring.is(ModItems.SPIRIT_HERB_RING.get()),
                    ModDataComponents.HERB_STORAGE_ITEMS,
                    HerbStorageItem.MAX_SLOT_COUNT,
                    ring -> HerbStorageItem.getSlotCount(ring),
                    HerbStorageItem::isAllowedItem
            );
        }
        if (!stack.isEmpty() && PillFormulaStorageItem.isAllowedItem(stack)) {
            insertIntoMatchingRings(
                    player,
                    stack,
                    ring -> ring.is(ModItems.ALCHEMY_STORAGE_RING.get()),
                    ModDataComponents.PILL_FORMULA_STORAGE_ITEMS,
                    PillFormulaStorageItem.MAX_SLOT_COUNT,
                    ring -> PillFormulaStorageItem.getSlotCount(ring),
                    PillFormulaStorageItem::isAllowedItem
            );
        }

        if (stack.getCount() < before) {
            player.getInventory().setChanged();
            return true;
        }
        return false;
    }

    private static void insertIntoMatchingRings(
            Player player,
            ItemStack source,
            Predicate<ItemStack> ringPredicate,
            Supplier<DataComponentType<List<ItemStack>>> component,
            int maxSlots,
            SlotCountGetter slotCountGetter,
            Predicate<ItemStack> itemPredicate
    ) {
        for (int i = 0; i < player.getInventory().getContainerSize() && !source.isEmpty(); i++) {
            ItemStack ring = player.getInventory().getItem(i);
            if (!ring.isEmpty() && ringPredicate.test(ring)) {
                insertIntoRing(source, ring, RpgItemDataBridge.type(component), maxSlots, slotCountGetter.getSlotCount(ring), itemPredicate);
            }
        }
    }

    private static void insertIntoRing(
            ItemStack source,
            ItemStack ring,
            DataComponentType<List<ItemStack>> component,
            int maxSlots,
            int unlockedSlots,
            Predicate<ItemStack> itemPredicate
    ) {
        if (source.isEmpty() || unlockedSlots <= 0) {
            return;
        }

        int safeMaxSlots = Math.max(0, maxSlots);
        int safeUnlocked = Math.max(0, Math.min(unlockedSlots, safeMaxSlots));
        List<ItemStack> stored = normalizeStoredItems(RpgItemDataBridge.getOrDefault(ring, component, List.of()), safeMaxSlots, itemPredicate);

        for (int i = 0; i < safeUnlocked && !source.isEmpty(); i++) {
            ItemStack existing = stored.get(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, source)) {
                continue;
            }
            int room = existing.getMaxStackSize() - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int moved = Math.min(room, source.getCount());
            existing.grow(moved);
            source.shrink(moved);
        }

        for (int i = 0; i < safeUnlocked && !source.isEmpty(); i++) {
            if (!stored.get(i).isEmpty()) {
                continue;
            }
            int moved = Math.min(source.getCount(), source.getMaxStackSize());
            stored.set(i, source.copyWithCount(moved));
            source.shrink(moved);
        }

        RpgItemDataBridge.set(ring, component, StorageRingSorter.compactAndSort(stored, maxSlots, itemPredicate, ringCategory(component)));
    }

    private static List<ItemStack> normalizeStoredItems(List<ItemStack> stored, int maxSlots, Predicate<ItemStack> itemPredicate) {
        List<ItemStack> normalized = new ArrayList<>(maxSlots);
        for (int i = 0; i < maxSlots; i++) {
            ItemStack stack = i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY;
            normalized.add(!stack.isEmpty() && itemPredicate.test(stack) ? stack : ItemStack.EMPTY);
        }
        return normalized;
    }

    @FunctionalInterface
    private interface SlotCountGetter {
        int getSlotCount(ItemStack stack);
    }

    private static java.util.function.ToIntFunction<ItemStack> ringCategory(DataComponentType<List<ItemStack>> component) {
        return component == RpgItemDataBridge.type(ModDataComponents.PILL_FORMULA_STORAGE_ITEMS)
                ? PillFormulaStorageItem::sortCategory
                : HerbStorageItem::sortCategory;
    }
}
