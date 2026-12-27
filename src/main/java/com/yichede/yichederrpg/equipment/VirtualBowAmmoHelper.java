package com.yichede.yichederrpg.equipment;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

public final class VirtualBowAmmoHelper {
    private VirtualBowAmmoHelper() {
    }

    public static boolean isSupportedWeapon(ItemStack weapon) {
        return weapon != null
                && !weapon.isEmpty()
                && (weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem);
    }

    public static boolean hasUsableAmmo(Player player, ItemStack weapon) {
        if (player == null || !isSupportedWeapon(weapon)) {
            return false;
        }
        if (weapon.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(weapon)) {
            return true;
        }
        return player.getAbilities().instabuild || !player.getProjectile(weapon).isEmpty();
    }
}
