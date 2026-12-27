package com.yichede.yichederrpg.platform;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.Optional;

public final class RpgArmorBridge {
    private RpgArmorBridge() {
    }

    public static boolean isHumanoidArmor(ItemStack stack) {
        return armorType(stack).isPresent();
    }

    public static Optional<ArmorType> armorType(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null) {
            return Optional.empty();
        }
        return armorType(equippable.slot());
    }

    public static Optional<ArmorType> armorType(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> Optional.of(ArmorType.HELMET);
            case CHEST -> Optional.of(ArmorType.CHESTPLATE);
            case LEGS -> Optional.of(ArmorType.LEGGINGS);
            case FEET -> Optional.of(ArmorType.BOOTS);
            default -> Optional.empty();
        };
    }
}
