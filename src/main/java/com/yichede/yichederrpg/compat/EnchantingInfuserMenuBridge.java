package com.yichede.yichederrpg.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Stable view exposed by the optional Enchanting Infuser menu mixin. */
public interface EnchantingInfuserMenuBridge {
    ItemStack yichederrpg$getEnchantableStack();

    ItemEnchantments yichederrpg$getItemEnchantments();

    ItemEnchantments yichederrpg$getOriginalEnchantments();
}
