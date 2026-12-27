package com.yichede.yichederrpg.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomModelData;

public final class RpgVanillaItemDataBridge {
    private RpgVanillaItemDataBridge() {
    }

    public static boolean hasCustomName(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_NAME);
    }

    public static void setCustomName(ItemStack stack, Component name) {
        stack.set(DataComponents.CUSTOM_NAME, name);
    }

    public static void removeCustomName(ItemStack stack) {
        stack.remove(DataComponents.CUSTOM_NAME);
    }

    public static int repairCost(ItemStack stack) {
        return stack.getOrDefault(DataComponents.REPAIR_COST, 0);
    }

    public static void setRepairCost(ItemStack stack, int repairCost) {
        stack.set(DataComponents.REPAIR_COST, Math.max(0, repairCost));
    }

    public static ChargedProjectiles chargedProjectiles(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
    }

    public static void removeGlintOverride(ItemStack stack) {
        stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
    }

    public static CustomModelData customModelData(ItemStack stack) {
        return stack.get(DataComponents.CUSTOM_MODEL_DATA);
    }

    public static void setCustomModelData(ItemStack stack, CustomModelData data) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, data);
    }
}
