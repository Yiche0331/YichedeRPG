package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public final class EquipmentAffinityHelper {
    private EquipmentAffinityHelper() {
    }

    public static void setAffinity(ItemStack stack, EquipmentAffinity primary) {
        setAffinity(stack, primary, null);
    }

    public static void setAffinity(ItemStack stack, EquipmentAffinity primary, EquipmentAffinity secondary) {
        if (stack.isEmpty() || primary == null) {
            return;
        }
        RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_PRIMARY_AFFINITY, primary.id());
        RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_SECONDARY_AFFINITY,
                secondary != null && secondary != primary ? secondary.id() : "");
    }

    public static void setStarterAffinity(ItemStack stack, PlayerClass playerClass) {
        EquipmentProfile profile = EquipmentProfileHelper.profileForLegacyClass(playerClass, false);
        EquipmentProfileHelper.setProfile(stack, profile);
    }

    public static void setSetAffinity(ItemStack stack, EquipmentSetHelper.SetArchetype archetype) {
        EquipmentProfileHelper.ensureProfile(stack);
    }

    public static void setInferredAffinity(ItemStack stack) {
        EquipmentProfileHelper.ensureProfile(stack);
    }

    public static List<EquipmentAffinity> affinities(ItemStack stack) {
        Optional<EquipmentAffinity> primary = primary(stack);
        if (primary.isEmpty()) {
            return List.of();
        }
        List<EquipmentAffinity> result = new ArrayList<>();
        result.add(primary.get());
        secondary(stack, primary.get()).ifPresent(result::add);
        return List.copyOf(result);
    }

    public static EquipmentSetHelper.SetArchetype chooseCompatibleArchetype(ItemStack stack, Random random) {
        List<EquipmentSetHelper.SetArchetype> candidates = compatibleArchetypes(stack);
        return candidates.get(random.nextInt(candidates.size()));
    }

    private static Optional<EquipmentAffinity> primary(ItemStack stack) {
        String stored = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.EQUIPMENT_PRIMARY_AFFINITY, "");
        Optional<EquipmentAffinity> storedAffinity = EquipmentAffinity.fromId(stored);
        if (storedAffinity.isPresent()) {
            return storedAffinity;
        }
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(EquipmentProfileHelper.resolveProfile(stack).primaryAffinity());
    }

    private static Optional<EquipmentAffinity> secondary(ItemStack stack, EquipmentAffinity primary) {
        String stored = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.EQUIPMENT_SECONDARY_AFFINITY, "");
        Optional<EquipmentAffinity> storedAffinity = EquipmentAffinity.fromId(stored)
                .filter(affinity -> affinity != primary);
        if (storedAffinity.isPresent()) {
            return storedAffinity;
        }
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        EquipmentAffinity secondary = EquipmentProfileHelper.resolveProfile(stack).secondaryAffinity();
        return Optional.ofNullable(secondary).filter(affinity -> affinity != primary);
    }

    private static List<EquipmentSetHelper.SetArchetype> compatibleArchetypes(ItemStack stack) {
        return switch (EquipmentProfileHelper.resolveProfile(stack)) {
            case HEAVY_MELEE, MELEE_WEAPON, GUARDIAN_PLATE, GUARDIAN_SHIELD -> List.of(
                    EquipmentSetHelper.SetArchetype.STRENGTH,
                    EquipmentSetHelper.SetArchetype.VITALITY);
            case LIGHT_STABBING, STABBING_WEAPON -> List.of(
                    EquipmentSetHelper.SetArchetype.AGILITY,
                    EquipmentSetHelper.SetArchetype.STRENGTH);
            case LEATHER_SHOOTING, SHOOTING_WEAPON -> List.of(
                    EquipmentSetHelper.SetArchetype.AGILITY,
                    EquipmentSetHelper.SetArchetype.LUCK);
            case TACTICAL_FIREARM, FIREARM_WEAPON -> List.of(
                    EquipmentSetHelper.SetArchetype.STRENGTH,
                    EquipmentSetHelper.SetArchetype.LUCK);
            case ARCANE_ROBE, ARCANE_FOCUS -> List.of(EquipmentSetHelper.SetArchetype.INTELLIGENCE);
            case LUCK_GEAR, UTILITY_TOOL -> List.of(
                    EquipmentSetHelper.SetArchetype.LUCK,
                    EquipmentSetHelper.SetArchetype.INTELLIGENCE);
        };
    }
}
