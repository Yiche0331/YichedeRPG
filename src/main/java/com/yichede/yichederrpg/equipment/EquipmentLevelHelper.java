package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.world.item.ItemStack;

public final class EquipmentLevelHelper {
    private EquipmentLevelHelper() {
    }

    public static int getMaxEquipmentLevel() {
        return com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL;
    }

    public static int clampLevel(int level) {
        return Math.max(1, Math.min(level, getMaxEquipmentLevel()));
    }

    public static int setLevel(ItemStack stack, int level) {
        int oldMaxDamage = 0;
        int oldDamage = 0;
        boolean wasBroken = false;
        if (stack.isDamageableItem()) {
            oldMaxDamage = stack.getMaxDamage();
            oldDamage = stack.getDamageValue();
            wasBroken = oldMaxDamage > 0 && oldDamage >= oldMaxDamage;
        }

        int clamped = clampLevel(level);
        RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_LEVEL, clamped);
        rescaleDamageAfterLevelChange(stack, oldMaxDamage, oldDamage, wasBroken);
        return clamped;
    }

    public static int getEffectiveLevel(ItemStack stack) {
        int level = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.EQUIPMENT_LEVEL, 0);
        return level <= 0 ? 0 : clampLevel(level);
    }

    public static int getTotalGrowthLevel(ItemStack stack) {
        int storedLevel = getEffectiveLevel(stack);
        if (storedLevel <= 0) {
            return 0;
        }

        // New progression equipment stores a 1-100 local level plus an explicit tier.
        // Legacy and dedicated equipment without that component already stores an absolute level.
        if (!RpgItemDataBridge.has(stack, ModDataComponents.EQUIPMENT_TIER)) {
            return storedLevel;
        }
        return EquipmentProgression.totalGrowthRequirement(stack, storedLevel);
    }

    public static boolean capStoredLevel(ItemStack stack) {
        if (stack.isEmpty() || !RpgItemDataBridge.has(stack, ModDataComponents.EQUIPMENT_LEVEL)) {
            return false;
        }
        int level = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.EQUIPMENT_LEVEL, 0);
        if (level <= 0) {
            return false;
        }
        int clamped = clampLevel(level);
        if (clamped == level) {
            return false;
        }
        setLevel(stack, clamped);
        return true;
    }

    private static void rescaleDamageAfterLevelChange(ItemStack stack, int oldMaxDamage, int oldDamage, boolean wasBroken) {
        if (oldMaxDamage <= 0 || oldDamage <= 0 || !stack.isDamageableItem()) {
            return;
        }
        int newMaxDamage = stack.getMaxDamage();
        if (newMaxDamage <= 0) {
            return;
        }
        if (wasBroken) {
            stack.setDamageValue(newMaxDamage);
            return;
        }
        double damageRatio = Math.max(0.0, Math.min(1.0, oldDamage / (double) oldMaxDamage));
        int newDamage = (int) Math.round(newMaxDamage * damageRatio);
        stack.setDamageValue(Math.max(0, Math.min(newDamage, newMaxDamage - 1)));
    }
}
