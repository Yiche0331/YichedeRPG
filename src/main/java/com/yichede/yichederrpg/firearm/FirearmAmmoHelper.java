package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.firearm.item.FirearmAmmoItem;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class FirearmAmmoHelper {
    private FirearmAmmoHelper() {
    }

    public static ItemStack findAmmo(Player player, String preferredAmmoId) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack preferred = findAmmoInInventory(player, preferredAmmoId);
        if (!preferred.isEmpty()) {
            return preferred;
        }
        return findAmmoInInventory(player, "");
    }

    public static int consumeAmmo(Player player, String ammoId, int amount) {
        if (player == null || amount <= 0 || player.getAbilities().instabuild) {
            return amount;
        }
        int remaining = amount;
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            remaining = consumeFromStack(stack, ammoId, remaining);
            if (remaining <= 0) {
                break;
            }
        }
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            remaining = consumeFromStack(stack, ammoId, remaining);
            if (remaining <= 0) {
                break;
            }
        }
        player.getInventory().setChanged();
        return amount - remaining;
    }

    public static String itemId(ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        Identifier id = RpgRegistryBridge.itemId(stack.getItem());
        return id == null ? "" : id.toString();
    }

    public static FirearmAmmoItem ammoItem(String ammoId) {
        if (ammoId == null || ammoId.isBlank()) {
            return null;
        }
        Identifier id = Identifier.tryParse(ammoId);
        if (id == null) {
            return null;
        }
        Item item = RpgRegistryBridge.itemOrAir(id);
        return item instanceof FirearmAmmoItem ammo ? ammo : null;
    }

    private static ItemStack findAmmoInInventory(Player player, String preferredAmmoId) {
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            if (isMatchingAmmo(stack, preferredAmmoId)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (isMatchingAmmo(stack, preferredAmmoId)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static int consumeFromStack(ItemStack stack, String ammoId, int remaining) {
        if (remaining <= 0 || !isMatchingAmmo(stack, ammoId)) {
            return remaining;
        }
        int consumed = Math.min(remaining, stack.getCount());
        stack.shrink(consumed);
        return remaining - consumed;
    }

    private static boolean isMatchingAmmo(ItemStack stack, String preferredAmmoId) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FirearmAmmoItem) || !stack.is(FirearmTags.FIREARM_AMMO)) {
            return false;
        }
        return preferredAmmoId == null || preferredAmmoId.isBlank() || itemId(stack).equals(preferredAmmoId);
    }
}
