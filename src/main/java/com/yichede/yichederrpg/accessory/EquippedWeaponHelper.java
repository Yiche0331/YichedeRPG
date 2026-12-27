package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;

public final class EquippedWeaponHelper {
    private EquippedWeaponHelper() {
    }

    public static ItemStack getEquippedWeapon(Player player) {
        return ItemStack.EMPTY;
    }

    public static ItemStack getPrimaryWeapon(Player player) {
        return player == null ? ItemStack.EMPTY : player.getMainHandItem();
    }

    public static boolean isWeaponItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        boolean rpgWeapon = RPGSystemAPI.getEquipmentAPI()
                .map(api -> api.isValidWeapon(stack))
                .orElse(false);
        if (rpgWeapon) {
            return true;
        }
        return stack.is(ItemTags.SWORDS)
                || stack.is(ItemTags.SPEARS)
                || stack.is(ItemTags.AXES)
                || stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem
                || stack.getItem() instanceof FirearmItem
                || stack.getItem() instanceof TridentItem
                || stack.getItem() instanceof MaceItem;
    }
}
