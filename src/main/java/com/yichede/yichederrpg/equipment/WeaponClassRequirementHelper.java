package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.job.PlayerClass;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class WeaponClassRequirementHelper {
    private WeaponClassRequirementHelper() {
    }

    public static boolean canUse(Player player, ItemStack stack, IEquipmentAPI equipmentAPI) {
        return true;
    }

    public static boolean hasClassRequirement(ItemStack stack, IEquipmentAPI equipmentAPI) {
        return false;
    }

    public static Component requiredClassText(ItemStack stack, IEquipmentAPI equipmentAPI) {
        return Component.empty();
    }

    public static List<PlayerClass> requiredClasses(ItemStack stack, IEquipmentAPI equipmentAPI) {
        return List.of();
    }
}
