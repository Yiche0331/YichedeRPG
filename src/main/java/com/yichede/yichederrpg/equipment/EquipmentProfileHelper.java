package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.item.FirstJobArmorItem;
import com.yichede.yichederrpg.item.RiftHunterBowItem;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;

import java.util.Optional;

public final class EquipmentProfileHelper {
    private EquipmentProfileHelper() {
    }

    public static void setProfile(ItemStack stack, EquipmentProfile profile) {
        if (stack.isEmpty() || profile == null) {
            return;
        }
        RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_PROFILE, profile.id());
        EquipmentAffinityHelper.setAffinity(stack, profile.primaryAffinity(), profile.secondaryAffinity());
    }

    public static EquipmentProfile ensureProfile(ItemStack stack) {
        EquipmentProfile profile = resolveProfile(stack);
        setProfile(stack, profile);
        return profile;
    }

    public static EquipmentProfile resolveProfile(ItemStack stack) {
        return storedProfile(stack).orElseGet(() -> inferProfile(stack));
    }

    public static Optional<EquipmentProfile> storedProfile(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return EquipmentProfile.fromId(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.EQUIPMENT_PROFILE, ""));
    }

    public static EquipmentProfile profileForLegacyClass(PlayerClass playerClass, boolean armor) {
        PlayerClass safeClass = playerClass == null ? PlayerClass.NONE : playerClass;
        return switch (safeClass.baseClass()) {
            case WARRIOR -> armor ? EquipmentProfile.HEAVY_MELEE : EquipmentProfile.MELEE_WEAPON;
            case ASSASSIN -> armor ? EquipmentProfile.LIGHT_STABBING : EquipmentProfile.STABBING_WEAPON;
            case HUNTER -> armor ? EquipmentProfile.LEATHER_SHOOTING : EquipmentProfile.SHOOTING_WEAPON;
            case SPIRIT_GUNNER -> armor ? EquipmentProfile.TACTICAL_FIREARM : EquipmentProfile.FIREARM_WEAPON;
            case MAGE -> armor ? EquipmentProfile.ARCANE_ROBE : EquipmentProfile.ARCANE_FOCUS;
            default -> armor ? EquipmentProfile.HEAVY_MELEE : EquipmentProfile.MELEE_WEAPON;
        };
    }

    public static boolean isStaffPath(String path) {
        return path != null && path.contains("staff");
    }

    public static boolean isDaggerPath(String path) {
        return path != null
                && (path.contains("dagger")
                || path.contains("stiletto")
                || path.contains("dualblade"));
    }

    public static String itemPath(ItemStack stack) {
        Identifier id = RpgRegistryBridge.itemId(stack.getItem());
        return id == null ? "" : id.getPath();
    }

    private static EquipmentProfile inferProfile(ItemStack stack) {
        if (stack.isEmpty()) {
            return EquipmentProfile.MELEE_WEAPON;
        }

        String path = itemPath(stack);
        if (stack.getItem() instanceof FirstJobArmorItem firstJobArmor) {
            return profileForLegacyClass(firstJobArmor.requiredClass(), true);
        }
        if (isStaffPath(path)) {
            return EquipmentProfile.ARCANE_FOCUS;
        }
        if (isDaggerPath(path)) {
            return EquipmentProfile.STABBING_WEAPON;
        }
        if (stack.getItem() instanceof FirearmItem) {
            return EquipmentProfile.FIREARM_WEAPON;
        }
        if (stack.getItem() instanceof RiftHunterBowItem
                || stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem) {
            return EquipmentProfile.SHOOTING_WEAPON;
        }
        if (stack.getItem() instanceof ShieldItem) {
            return EquipmentProfile.GUARDIAN_SHIELD;
        }
        if (RpgArmorBridge.isHumanoidArmor(stack)) {
            return armorProfile(path);
        }
        if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)) {
            return EquipmentProfile.UTILITY_TOOL;
        }
        return EquipmentProfile.MELEE_WEAPON;
    }

    private static EquipmentProfile armorProfile(String path) {
        if (path.contains("leather")) {
            return EquipmentProfile.LEATHER_SHOOTING;
        }
        if (path.contains("chainmail")) {
            return EquipmentProfile.LIGHT_STABBING;
        }
        if (path.contains("golden") || path.contains("gold_")) {
            return EquipmentProfile.LUCK_GEAR;
        }
        return EquipmentProfile.HEAVY_MELEE;
    }
}
