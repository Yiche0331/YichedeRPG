package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class EquipmentWearRestrictionHelper {
    private EquipmentWearRestrictionHelper() {
    }

    public enum BlockReason {
        NONE,
        LEVEL;

        public boolean blocked() {
            return this != NONE;
        }
    }

    public static boolean canEquipInSlot(LivingEntity entity, ItemStack stack, EquipmentSlot slot) {
        if (!(entity instanceof Player player) || stack.isEmpty()) {
            return true;
        }
        if (slot == null || slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
            return true;
        }
        return RPGSystemAPI.getEquipmentAPI()
                .map(api -> !blockReason(player, stack, api).blocked())
                .orElse(true);
    }

    public static BlockReason blockReason(Player player, ItemStack stack, IEquipmentAPI equipmentAPI) {
        if (player == null || stack.isEmpty() || player.isCreative()) {
            return BlockReason.NONE;
        }

        int requiredGrowthLevel = EquipmentSetHelper.getRequiredGrowthLevel(stack);
        if (equipmentAPI.isRPGEquipment(stack)
                && requiredGrowthLevel > 0
                && PlayerEffectiveLevel.totalGrowthLevel(player) < requiredGrowthLevel) {
            return BlockReason.LEVEL;
        }

        return BlockReason.NONE;
    }

    public static Component blockedMessage(Player player, ItemStack stack, IEquipmentAPI equipmentAPI, BlockReason reason) {
        return switch (reason) {
            case LEVEL -> Component.translatable(
                    "message.yichederrpg.equipment_level_required",
                    EquipmentSetHelper.getRequiredGrowthLevel(stack),
                    PlayerEffectiveLevel.totalGrowthLevel(player)
            );
            case NONE -> Component.empty();
        };
    }
}
