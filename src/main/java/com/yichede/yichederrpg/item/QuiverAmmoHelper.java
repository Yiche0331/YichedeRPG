package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;
import java.util.function.Predicate;

public final class QuiverAmmoHelper {
    private QuiverAmmoHelper() {
    }

    public static ItemStack findFirstAmmo(Player player, ItemStack weapon) {
        if (player == null || weapon.isEmpty() || !(weapon.getItem() instanceof ProjectileWeaponItem projectileWeapon)) {
            return ItemStack.EMPTY;
        }

        Predicate<ItemStack> supported = projectileWeapon.getAllSupportedProjectiles(weapon);
        Inventory inventory = player.getInventory();
        for (int inventorySlot = 0; inventorySlot < inventory.getContainerSize(); inventorySlot++) {
            ItemStack quiver = inventory.getItem(inventorySlot);
            if (!isQuiver(quiver)) {
                continue;
            }

            List<ItemStack> stored = QuiverItem.normalizeStoredItems(quiver);
            for (int quiverSlot = 0; quiverSlot < stored.size(); quiverSlot++) {
                ItemStack ammo = stored.get(quiverSlot);
                if (QuiverItem.isAllowedItem(ammo) && supported.test(ammo)) {
                    ItemStack marked = ammo.copy();
                    markSource(marked, inventorySlot, quiverSlot);
                    return marked;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasSource(ItemStack stack) {
        return RpgItemDataBridge.has(stack, ModDataComponents.QUIVER_SOURCE_INVENTORY_SLOT)
                && RpgItemDataBridge.has(stack, ModDataComponents.QUIVER_SOURCE_SLOT);
    }

    public static void copySource(ItemStack source, ItemStack target) {
        if (!hasSource(source) || target.isEmpty() || hasSource(target)) {
            return;
        }
        int inventorySlot = RpgItemDataBridge.getOrDefault(source, ModDataComponents.QUIVER_SOURCE_INVENTORY_SLOT, -1);
        int quiverSlot = RpgItemDataBridge.getOrDefault(source, ModDataComponents.QUIVER_SOURCE_SLOT, -1);
        if (inventorySlot >= 0 && quiverSlot >= 0) {
            markSource(target, inventorySlot, quiverSlot);
        }
    }

    public static ItemStack useMarkedAmmo(ItemStack weapon, ItemStack projectile, LivingEntity holder, boolean forceInfinite) {
        if (!hasSource(projectile) || !(holder instanceof Player player)) {
            return ItemStack.EMPTY;
        }

        ItemStack cleanProjectile = cleanSource(projectile.copy());
        int ammoToUse = !forceInfinite
                && holder.level() instanceof ServerLevel serverLevel
                && !(holder.hasInfiniteMaterials()
                        || (cleanProjectile.getItem() instanceof ArrowItem arrow
                                && arrow.isInfinite(cleanProjectile, weapon, holder)))
                ? EnchantmentHelper.processAmmoUse(serverLevel, weapon, cleanProjectile, 1)
                : 0;
        if (ammoToUse > cleanProjectile.getCount()) {
            return ItemStack.EMPTY;
        }

        if (ammoToUse == 0) {
            ItemStack copy = cleanProjectile.copyWithCount(1);
            copy.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
            return copy;
        }

        return consumeFromQuiver(player, projectile, cleanProjectile, ammoToUse);
    }

    private static void markSource(ItemStack stack, int inventorySlot, int quiverSlot) {
        RpgItemDataBridge.set(stack, ModDataComponents.QUIVER_SOURCE_INVENTORY_SLOT, inventorySlot);
        RpgItemDataBridge.set(stack, ModDataComponents.QUIVER_SOURCE_SLOT, quiverSlot);
    }

    private static ItemStack consumeFromQuiver(Player player, ItemStack markedProjectile, ItemStack cleanProjectile, int amount) {
        Source source = sourceFromMarker(player, markedProjectile, cleanProjectile, amount);
        if (source == null) {
            return ItemStack.EMPTY;
        }

        List<ItemStack> stored = QuiverItem.normalizeStoredItems(source.quiver());
        ItemStack storedAmmo = stored.get(source.quiverSlot());
        if (storedAmmo.getCount() < amount || !ItemStack.isSameItemSameComponents(storedAmmo, cleanProjectile)) {
            return ItemStack.EMPTY;
        }

        ItemStack used = storedAmmo.split(amount);
        if (storedAmmo.isEmpty()) {
            stored.set(source.quiverSlot(), ItemStack.EMPTY);
        }
        QuiverItem.saveStoredItems(source.quiver(), stored);
        player.getInventory().setChanged();
        if (player.containerMenu != null) {
            player.containerMenu.broadcastChanges();
        }
        return cleanSource(used);
    }

    private static Source sourceFromMarker(Player player, ItemStack markedProjectile, ItemStack cleanProjectile, int amount) {
        int inventorySlot = RpgItemDataBridge.getOrDefault(markedProjectile, ModDataComponents.QUIVER_SOURCE_INVENTORY_SLOT, -1);
        int quiverSlot = RpgItemDataBridge.getOrDefault(markedProjectile, ModDataComponents.QUIVER_SOURCE_SLOT, -1);
        Inventory inventory = player.getInventory();
        if (inventorySlot >= 0 && inventorySlot < inventory.getContainerSize()) {
            ItemStack quiver = inventory.getItem(inventorySlot);
            if (isMatchingSource(quiver, quiverSlot, cleanProjectile, amount)) {
                return new Source(quiver, quiverSlot);
            }
        }

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack quiver = inventory.getItem(slot);
            if (!isQuiver(quiver)) {
                continue;
            }
            List<ItemStack> stored = QuiverItem.normalizeStoredItems(quiver);
            for (int i = 0; i < stored.size(); i++) {
                ItemStack candidate = stored.get(i);
                if (candidate.getCount() >= amount && ItemStack.isSameItemSameComponents(candidate, cleanProjectile)) {
                    return new Source(quiver, i);
                }
            }
        }
        return null;
    }

    private static boolean isMatchingSource(ItemStack quiver, int quiverSlot, ItemStack cleanProjectile, int amount) {
        if (!isQuiver(quiver) || quiverSlot < 0 || quiverSlot >= QuiverItem.SLOT_COUNT) {
            return false;
        }
        List<ItemStack> stored = QuiverItem.normalizeStoredItems(quiver);
        ItemStack ammo = stored.get(quiverSlot);
        return ammo.getCount() >= amount && ItemStack.isSameItemSameComponents(ammo, cleanProjectile);
    }

    private static ItemStack cleanSource(ItemStack stack) {
        RpgItemDataBridge.remove(stack, ModDataComponents.QUIVER_SOURCE_INVENTORY_SLOT);
        RpgItemDataBridge.remove(stack, ModDataComponents.QUIVER_SOURCE_SLOT);
        return stack;
    }

    private static boolean isQuiver(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.QUIVER.get());
    }

    private record Source(ItemStack quiver, int quiverSlot) {
    }
}
