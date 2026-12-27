package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.ArrayList;
import java.util.List;

public final class DroppedEquipmentBaseBonusHelper {
    private DroppedEquipmentBaseBonusHelper() {
    }

    public static boolean applyBaseBonuses(ItemStack stack) {
        if (stack.isEmpty() || FixedEquipmentBonusHelper.hasBonuses(stack)) {
            return false;
        }

        int level = Math.max(1, EquipmentLevelHelper.getEffectiveLevel(stack));
        int tier = EquipmentProgression.getTier(stack);
        EquipmentProfile profile = EquipmentProfileHelper.resolveProfile(stack);
        List<FixedEquipmentBonusHelper.Bonus> bonuses = new ArrayList<>();

        var armorType = RpgArmorBridge.armorType(stack);
        if (armorType.isPresent()) {
            addArmorBonuses(bonuses, armorType.get(), profile, tier, level);
        } else {
            addWeaponBonuses(bonuses, profile, tier, level);
        }
        EquipmentProfileStatHelper.identityBonus(stack).ifPresent(bonuses::add);

        if (bonuses.isEmpty()) {
            return false;
        }
        EquipmentProfileHelper.setProfile(stack, profile);
        FixedEquipmentBonusHelper.setBonuses(stack, bonuses.toArray(FixedEquipmentBonusHelper.Bonus[]::new));
        return true;
    }

    private static void addArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                        ArmorType type,
                                        EquipmentProfile profile,
                                        int tier,
                                        int level) {
        switch (profile) {
            case ARCANE_ROBE, ARCANE_FOCUS -> addArcaneArmorBonuses(bonuses, type, tier, level);
            case LIGHT_STABBING, STABBING_WEAPON -> addStabbingArmorBonuses(bonuses, type, tier, level);
            case LEATHER_SHOOTING, SHOOTING_WEAPON -> addShootingArmorBonuses(bonuses, type, tier, level);
            case TACTICAL_FIREARM, FIREARM_WEAPON -> addFirearmArmorBonuses(bonuses, type, tier, level);
            case GUARDIAN_PLATE, GUARDIAN_SHIELD -> addGuardianArmorBonuses(bonuses, type, tier, level);
            case LUCK_GEAR -> addLuckArmorBonuses(bonuses, type, tier, level);
            default -> addMeleeArmorBonuses(bonuses, type, tier, level);
        }
    }

    private static void addMeleeArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                             ArmorType type,
                                             int tier,
                                             int level) {
        switch (type) {
            case HELMET -> addDefenseHealth(bonuses, 8.0D, 25.0D, tier, level);
            case CHESTPLATE -> addDefenseHealth(bonuses, 18.0D, 65.0D, tier, level);
            case LEGGINGS -> addDefenseHealth(bonuses, 13.0D, 46.0D, tier, level);
            case BOOTS -> addDefenseHealthMove(bonuses, 7.0D, 22.0D, 1.5D, tier, level);
            default -> {
            }
        }
    }

    private static void addGuardianArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                ArmorType type,
                                                int tier,
                                                int level) {
        switch (type) {
            case HELMET -> addDefenseHealthMagicDefense(bonuses, 9.0D, 32.0D, 2.0D, tier, level);
            case CHESTPLATE -> addDefenseHealthMagicDefense(bonuses, 21.0D, 82.0D, 5.0D, tier, level);
            case LEGGINGS -> addDefenseHealthMagicDefense(bonuses, 15.0D, 58.0D, 4.0D, tier, level);
            case BOOTS -> addDefenseHealthMagicDefense(bonuses, 8.0D, 27.0D, 2.0D, tier, level);
            default -> {
            }
        }
    }

    private static void addStabbingArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                ArmorType type,
                                                int tier,
                                                int level) {
        switch (type) {
            case HELMET -> addDefenseHealth(bonuses, 5.0D, 16.0D, tier, level);
            case CHESTPLATE -> addDefenseHealth(bonuses, 12.0D, 42.0D, tier, level);
            case LEGGINGS -> addDefenseHealth(bonuses, 9.0D, 30.0D, tier, level);
            case BOOTS -> addDefenseHealthMove(bonuses, 5.0D, 15.0D, 2.5D, tier, level);
            default -> {
            }
        }
    }

    private static void addShootingArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                ArmorType type,
                                                int tier,
                                                int level) {
        switch (type) {
            case HELMET -> addDefenseHealthMagicDefense(bonuses, 6.0D, 18.0D, 2.0D, tier, level);
            case CHESTPLATE -> addDefenseHealthMagicDefense(bonuses, 13.0D, 48.0D, 3.0D, tier, level);
            case LEGGINGS -> addDefenseHealthMagicDefense(bonuses, 9.0D, 34.0D, 2.0D, tier, level);
            case BOOTS -> {
                addDefenseHealthMagicDefense(bonuses, 5.0D, 17.0D, 1.0D, tier, level);
                addPercent(bonuses, AttributeTypes.MOVE_SPEED, 2.0D, tier, level);
            }
            default -> {
            }
        }
    }

    private static void addFirearmArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                               ArmorType type,
                                               int tier,
                                               int level) {
        switch (type) {
            case HELMET -> addDefenseHealthMagicDefense(bonuses, 7.0D, 20.0D, 1.0D, tier, level);
            case CHESTPLATE -> addDefenseHealthMagicDefense(bonuses, 15.0D, 52.0D, 3.0D, tier, level);
            case LEGGINGS -> addDefenseHealthMagicDefense(bonuses, 10.0D, 36.0D, 2.0D, tier, level);
            case BOOTS -> {
                addDefenseHealthMagicDefense(bonuses, 6.0D, 19.0D, 1.0D, tier, level);
                addPercent(bonuses, AttributeTypes.MOVE_SPEED, 1.5D, tier, level);
            }
            default -> {
            }
        }
    }

    private static void addArcaneArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                              ArmorType type,
                                              int tier,
                                              int level) {
        switch (type) {
            case HELMET -> addDefenseHealthManaMagicDefense(bonuses, 2.0D, 10.0D, 18.0D, 5.0D, tier, level);
            case CHESTPLATE -> addDefenseHealthManaMagicDefense(bonuses, 4.0D, 24.0D, 48.0D, 13.0D, tier, level);
            case LEGGINGS -> addDefenseHealthManaMagicDefense(bonuses, 3.0D, 17.0D, 32.0D, 9.0D, tier, level);
            case BOOTS -> {
                addDefenseHealthManaMagicDefense(bonuses, 2.0D, 9.0D, 16.0D, 4.0D, tier, level);
                addPercent(bonuses, AttributeTypes.MOVE_SPEED, 1.0D, tier, level);
            }
            default -> {
            }
        }
    }

    private static void addLuckArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                            ArmorType type,
                                            int tier,
                                            int level) {
        switch (type) {
            case HELMET -> {
                addDefenseHealth(bonuses, 5.0D, 18.0D, tier, level);
                addFlat(bonuses, AttributeTypes.LUCK, 1.0D, tier, level);
            }
            case CHESTPLATE -> addDefenseHealthMagicDefense(bonuses, 12.0D, 44.0D, 2.0D, tier, level);
            case LEGGINGS -> addDefenseHealth(bonuses, 8.0D, 31.0D, tier, level);
            case BOOTS -> addDefenseHealthMove(bonuses, 5.0D, 17.0D, 2.0D, tier, level);
            default -> {
            }
        }
    }

    private static void addShieldBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses, int tier, int level) {
        addFlat(bonuses, AttributeTypes.DEFENSE, 9.0D, tier, level);
        addFlat(bonuses, AttributeTypes.MAX_HEALTH, 35.0D, tier, level);
        addFlat(bonuses, AttributeTypes.MAGIC_DEFENSE, 4.0D, tier, level);
    }

    private static void addWeaponBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                         EquipmentProfile profile,
                                         int tier,
                                         int level) {
        switch (profile) {
            case ARCANE_FOCUS, ARCANE_ROBE -> {
                addFlat(bonuses, AttributeTypes.MAGIC_ATTACK, 13.0D, tier, level);
                addFlat(bonuses, AttributeTypes.MAX_MANA, 22.0D, tier, level);
                addPercent(bonuses, AttributeTypes.COOLDOWN_REDUCTION, 1.5D, tier, level);
            }
            case STABBING_WEAPON, LIGHT_STABBING -> {
                addFlat(bonuses, AttributeTypes.PHYSICAL_ATTACK, 10.0D, tier, level);
                addPercent(bonuses, AttributeTypes.CRIT_RATE, 2.0D, tier, level);
                addPercent(bonuses, AttributeTypes.MOVE_SPEED, 1.0D, tier, level);
            }
            case SHOOTING_WEAPON, LEATHER_SHOOTING -> {
                addFlat(bonuses, AttributeTypes.PHYSICAL_ATTACK, 9.0D, tier, level);
                addPercent(bonuses, AttributeTypes.BOW_DRAW_SPEED, 6.0D, tier, level);
                addPercent(bonuses, AttributeTypes.CRIT_RATE, 1.0D, tier, level);
            }
            case FIREARM_WEAPON, TACTICAL_FIREARM -> {
                addFlat(bonuses, AttributeTypes.PHYSICAL_ATTACK, 11.0D, tier, level);
                addPercent(bonuses, AttributeTypes.CRIT_RATE, 2.0D, tier, level);
                addPercent(bonuses, AttributeTypes.COOLDOWN_REDUCTION, 1.0D, tier, level);
            }
            case GUARDIAN_SHIELD, GUARDIAN_PLATE -> addShieldBonuses(bonuses, tier, level);
            case UTILITY_TOOL -> {
                addFlat(bonuses, AttributeTypes.LUCK, 2.0D, tier, level);
                addFlat(bonuses, AttributeTypes.MAX_STAMINA, 20.0D, tier, level);
            }
            case LUCK_GEAR -> {
                addFlat(bonuses, AttributeTypes.LUCK, 3.0D, tier, level);
                addPercent(bonuses, AttributeTypes.CRIT_RATE, 1.0D, tier, level);
            }
            default -> {
                addFlat(bonuses, AttributeTypes.PHYSICAL_ATTACK, 12.0D, tier, level);
                addFlat(bonuses, AttributeTypes.MAX_STAMINA, 10.0D, tier, level);
            }
        }
    }

    private static void addDefenseHealth(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                         double defense,
                                         double health,
                                         int tier,
                                         int level) {
        addFlat(bonuses, AttributeTypes.DEFENSE, defense, tier, level);
        addFlat(bonuses, AttributeTypes.MAX_HEALTH, health, tier, level);
    }

    private static void addDefenseHealthMove(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                             double defense,
                                             double health,
                                             double moveSpeed,
                                             int tier,
                                             int level) {
        addDefenseHealth(bonuses, defense, health, tier, level);
        addPercent(bonuses, AttributeTypes.MOVE_SPEED, moveSpeed, tier, level);
    }

    private static void addDefenseHealthMagicDefense(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                     double defense,
                                                     double health,
                                                     double magicDefense,
                                                     int tier,
                                                     int level) {
        addDefenseHealth(bonuses, defense, health, tier, level);
        addFlat(bonuses, AttributeTypes.MAGIC_DEFENSE, magicDefense, tier, level);
    }

    private static void addDefenseHealthManaMagicDefense(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                         double defense,
                                                         double health,
                                                         double mana,
                                                         double magicDefense,
                                                         int tier,
                                                         int level) {
        addDefenseHealth(bonuses, defense, health, tier, level);
        addFlat(bonuses, AttributeTypes.MAX_MANA, mana, tier, level);
        addFlat(bonuses, AttributeTypes.MAGIC_DEFENSE, magicDefense, tier, level);
    }

    private static void addFlat(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                String attributeId,
                                double baseValue,
                                int tier,
                                int level) {
        double value = Math.max(1.0D, Math.round(baseValue * tierScale(tier) * levelScale(level)));
        bonuses.add(FixedEquipmentBonusHelper.bonus(attributeId, value));
    }

    private static void addPercent(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                   String attributeId,
                                   double baseValue,
                                   int tier,
                                   int level) {
        double value = Math.round(baseValue * percentTierScale(tier) * levelScale(level) * 10.0D) / 10.0D;
        if (value > 0.0D) {
            bonuses.add(FixedEquipmentBonusHelper.bonus(attributeId, value));
        }
    }

    private static double tierScale(int tier) {
        return switch (tier) {
            case EquipmentProgression.FIRST_ADVANCEMENT_TIER -> 1.0D;
            case EquipmentProgression.SECOND_ADVANCEMENT_TIER -> 1.45D;
            case EquipmentProgression.THIRD_ADVANCEMENT_TIER -> 1.95D;
            default -> 0.70D;
        };
    }

    private static double percentTierScale(int tier) {
        return switch (tier) {
            case EquipmentProgression.FIRST_ADVANCEMENT_TIER -> 1.0D;
            case EquipmentProgression.SECOND_ADVANCEMENT_TIER -> 1.30D;
            case EquipmentProgression.THIRD_ADVANCEMENT_TIER -> 1.60D;
            default -> 0.75D;
        };
    }

    private static double levelScale(int level) {
        double progress = (Math.max(1, Math.min(EquipmentProgression.LEVELS_PER_TIER, level)) - 1.0D)
                / (EquipmentProgression.LEVELS_PER_TIER - 1.0D);
        return 0.85D + progress * 0.45D;
    }
}
