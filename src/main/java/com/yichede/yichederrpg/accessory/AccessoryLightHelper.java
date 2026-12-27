package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class AccessoryLightHelper {

    private AccessoryLightHelper() {
    }

    public static int getLanternLuminance(Player player) {
        AccessoryContainer container = RpgPlayerBridge.accessories(player);
        ItemStack stack = container.getItem(AccessoryContainer.SLOT_LANTERN);
        return getItemLuminance(stack, player.isUnderWater());
    }

    public static int getItemLuminance(ItemStack stack, boolean submerged) {
        return LightCharmHelper.getLuminance(stack);
    }
}
