package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.equipment.Affix;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.equipment.affix.StatAffix;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.Optional;
import java.util.Set;

public final class EquipmentProfileStatHelper {
    private EquipmentProfileStatHelper() {
    }

    public static String coreAttribute(EquipmentProfile profile) {
        return switch (profile) {
            case HEAVY_MELEE, MELEE_WEAPON -> AttributeTypes.STRENGTH;
            case LIGHT_STABBING, STABBING_WEAPON, LEATHER_SHOOTING, SHOOTING_WEAPON -> AttributeTypes.AGILITY;
            case TACTICAL_FIREARM, FIREARM_WEAPON, LUCK_GEAR, UTILITY_TOOL -> AttributeTypes.LUCK;
            case ARCANE_ROBE, ARCANE_FOCUS -> AttributeTypes.INTELLIGENCE;
            case GUARDIAN_PLATE, GUARDIAN_SHIELD -> AttributeTypes.VITALITY;
        };
    }

    public static Optional<FixedEquipmentBonusHelper.Bonus> identityBonus(ItemStack stack) {
        if (stack.isEmpty()
                || !RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false)) {
            return Optional.empty();
        }

        EquipmentProfile profile = EquipmentProfileHelper.resolveProfile(stack);
        int level = Math.max(1, EquipmentLevelHelper.getEffectiveLevel(stack));
        int tier = EquipmentProgression.getTier(stack);
        double baseValue = RpgArmorBridge.armorType(stack)
                .map(EquipmentProfileStatHelper::armorIdentityBase)
                .orElse(2.5D);
        double value = Math.max(1.0D, Math.round(baseValue * tierScale(tier) * levelScale(level)));
        return Optional.of(FixedEquipmentBonusHelper.bonus(coreAttribute(profile), value));
    }

    public static boolean matchesPrimaryAffinity(Affix affix, EquipmentProfile profile) {
        return affinitiesFor(affix).contains(profile.primaryAffinity());
    }

    public static double affixWeightMultiplier(Affix affix, EquipmentProfile profile) {
        Set<EquipmentAffinity> affinities = affinitiesFor(affix);
        if (affinities.isEmpty()) {
            return 1.0D;
        }
        if (affinities.contains(profile.primaryAffinity())) {
            return 4.0D;
        }
        EquipmentAffinity secondary = profile.secondaryAffinity();
        if (secondary != null && affinities.contains(secondary)) {
            return 2.25D;
        }
        return 0.55D;
    }

    private static Set<EquipmentAffinity> affinitiesFor(Affix affix) {
        if (affix instanceof StatAffix statAffix) {
            return affinitiesForAttribute(statAffix.getAttributeId());
        }
        return switch (affix.getId().getPath()) {
            case "blood_drain", "storm_strike", "storm_wrath" -> Set.of(
                    EquipmentAffinity.MELEE, EquipmentAffinity.STABBING);
            case "soothing_guard", "soothing_guard_plus" -> Set.of(EquipmentAffinity.GUARDIAN);
            case "bow_volley", "bow_hailstorm" -> Set.of(EquipmentAffinity.SHOOTING);
            case "arcane_leech" -> Set.of(EquipmentAffinity.ARCANE);
            default -> Set.of();
        };
    }

    private static Set<EquipmentAffinity> affinitiesForAttribute(String attributeId) {
        return switch (attributeId) {
            case AttributeTypes.STRENGTH -> Set.of(EquipmentAffinity.MELEE);
            case AttributeTypes.AGILITY -> Set.of(EquipmentAffinity.STABBING, EquipmentAffinity.SHOOTING);
            case AttributeTypes.VITALITY -> Set.of(EquipmentAffinity.GUARDIAN);
            case AttributeTypes.INTELLIGENCE -> Set.of(EquipmentAffinity.ARCANE, EquipmentAffinity.SUPPORT);
            case AttributeTypes.LUCK -> Set.of(EquipmentAffinity.LUCK);
            case AttributeTypes.MAX_HEALTH, AttributeTypes.MAX_STAMINA -> Set.of(
                    EquipmentAffinity.GUARDIAN, EquipmentAffinity.MELEE, EquipmentAffinity.SUPPORT);
            case AttributeTypes.MAX_MANA, AttributeTypes.MAGIC_ATTACK, "magic_damage",
                    AttributeTypes.MAGIC_LIFESTEAL, AttributeTypes.MAGIC_PENETRATION -> Set.of(EquipmentAffinity.ARCANE);
            case AttributeTypes.PHYSICAL_ATTACK, AttributeTypes.PHYSICAL_LIFESTEAL,
                    AttributeTypes.PHYSICAL_PENETRATION -> Set.of(
                    EquipmentAffinity.MELEE, EquipmentAffinity.STABBING,
                    EquipmentAffinity.SHOOTING, EquipmentAffinity.FIREARM);
            case AttributeTypes.CRIT_RATE, AttributeTypes.CRIT_DAMAGE -> Set.of(
                    EquipmentAffinity.STABBING, EquipmentAffinity.SHOOTING,
                    EquipmentAffinity.FIREARM, EquipmentAffinity.LUCK);
            case AttributeTypes.ATTACK_SPEED, AttributeTypes.MOVE_SPEED -> Set.of(
                    EquipmentAffinity.STABBING, EquipmentAffinity.SHOOTING);
            case AttributeTypes.BOW_DRAW_SPEED, "ranged_damage" -> Set.of(EquipmentAffinity.SHOOTING);
            case "melee_damage" -> Set.of(EquipmentAffinity.MELEE, EquipmentAffinity.STABBING);
            case AttributeTypes.COOLDOWN_REDUCTION -> Set.of(
                    EquipmentAffinity.ARCANE, EquipmentAffinity.FIREARM, EquipmentAffinity.SUPPORT);
            case AttributeTypes.DEFENSE, AttributeTypes.PHYSICAL_REDUCTION, AttributeTypes.MAGIC_REDUCTION,
                    AttributeTypes.MAGIC_DEFENSE, AttributeTypes.THORNS -> Set.of(EquipmentAffinity.GUARDIAN);
            case AttributeTypes.EVASION_RATE -> Set.of(EquipmentAffinity.STABBING, EquipmentAffinity.LUCK);
            default -> Set.of();
        };
    }

    private static double armorIdentityBase(ArmorType type) {
        return switch (type) {
            case HELMET, BOOTS -> 1.2D;
            case CHESTPLATE -> 3.0D;
            case LEGGINGS -> 2.0D;
            default -> 1.0D;
        };
    }

    private static double tierScale(int tier) {
        return switch (tier) {
            case EquipmentProgression.FIRST_ADVANCEMENT_TIER -> 1.0D;
            case EquipmentProgression.SECOND_ADVANCEMENT_TIER -> 1.45D;
            case EquipmentProgression.THIRD_ADVANCEMENT_TIER -> 1.95D;
            default -> 0.70D;
        };
    }

    private static double levelScale(int level) {
        double progress = (Math.max(1, Math.min(EquipmentProgression.LEVELS_PER_TIER, level)) - 1.0D)
                / (EquipmentProgression.LEVELS_PER_TIER - 1.0D);
        return 0.85D + progress * 0.45D;
    }
}
