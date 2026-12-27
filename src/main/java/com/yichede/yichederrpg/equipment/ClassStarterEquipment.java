package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

import java.util.ArrayList;
import java.util.List;

import static com.yichede.yichederrpg.equipment.FixedEquipmentBonusHelper.bonus;

public final class ClassStarterEquipment {
    public static final int STARTER_REFINE_LEVEL = 7;
    public static final int STARTER_LEVEL = 1;

    private ClassStarterEquipment() {
    }

    public static List<ItemStack> createSet(PlayerClass playerClass) {
        if (playerClass == null || playerClass == PlayerClass.NONE || playerClass.isApprentice()) {
            return List.of();
        }

        List<ItemStack> stacks = new ArrayList<>();
        addArmor(stacks, playerClass, ArmorType.HELMET);
        addArmor(stacks, playerClass, ArmorType.CHESTPLATE);
        addArmor(stacks, playerClass, ArmorType.LEGGINGS);
        addArmor(stacks, playerClass, ArmorType.BOOTS);
        if (playerClass.isFirstJob()) {
            ItemStack weapon = weapon(playerClass);
            if (!weapon.isEmpty()) {
                stacks.add(weapon);
            }
        }
        return List.copyOf(stacks);
    }

    public static List<ItemStack> createSet(int tier, StarterFlow flow) {
        StarterFlow safeFlow = flow == null ? StarterFlow.MELEE : flow;
        return createSet(safeFlow.classForTier(tier));
    }

    public static Component flowName(PlayerClass playerClass) {
        return Component.translatable("equipment_flow.yichederrpg." + flowId(playerClass));
    }

    public static Component flowName(StarterFlow flow) {
        StarterFlow safeFlow = flow == null ? StarterFlow.MELEE : flow;
        return Component.translatable("equipment_flow.yichederrpg." + safeFlow.id());
    }

    private static void addArmor(List<ItemStack> stacks, PlayerClass playerClass, ArmorType type) {
        ItemStack stack = ModItems.createFirstJobArmor(armorVisualClass(playerClass), STARTER_LEVEL, type);
        if (stack.isEmpty()) {
            return;
        }
        stacks.add(gear(stack, playerClass, partName(type), armorBonuses(playerClass, type)));
    }

    private static PlayerClass armorVisualClass(PlayerClass playerClass) {
        return playerClass == null ? PlayerClass.NONE : playerClass;
    }

    private static FixedEquipmentBonusHelper.Bonus[] armorBonuses(PlayerClass playerClass, ArmorType type) {
        List<FixedEquipmentBonusHelper.Bonus> bonuses = new ArrayList<>();
        int tier = starterTier(playerClass);

        addBaseArmorBonuses(bonuses, playerClass, type, tier);
        addFlowArmorBonuses(bonuses, playerClass, type, tier);
        return bonuses.toArray(FixedEquipmentBonusHelper.Bonus[]::new);
    }

    private static void addBaseArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                            PlayerClass playerClass,
                                            ArmorType type,
                                            int tier) {
        switch (safeBaseClass(playerClass)) {
            case WARRIOR -> addMeleeBaseArmorBonuses(bonuses, type, tier);
            case ASSASSIN -> addStabbingBaseArmorBonuses(bonuses, type, tier);
            case HUNTER -> addShootingBaseArmorBonuses(bonuses, type, tier);
            case SPIRIT_GUNNER -> addFirearmBaseArmorBonuses(bonuses, type, tier);
            case MAGE -> addArcaneBaseArmorBonuses(bonuses, type, tier);
            default -> addBalancedBaseArmorBonuses(bonuses, type, tier);
        }
    }

    private static void addMeleeBaseArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                ArmorType type,
                                                int tier) {
        double scale = tierScale(tier);
        switch (type) {
            case HELMET -> addDefenseHealth(bonuses, 14.0D, 45.0D, scale);
            case CHESTPLATE -> addDefenseHealth(bonuses, 32.0D, 105.0D, scale);
            case LEGGINGS -> addDefenseHealth(bonuses, 23.0D, 75.0D, scale);
            case BOOTS -> {
                addDefenseHealth(bonuses, 12.0D, 38.0D, scale);
                bonuses.add(bonus(AttributeTypes.MOVE_SPEED, percentByTier(tier, 2.0D, 3.0D, 4.0D)));
            }
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addStabbingBaseArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                   ArmorType type,
                                                   int tier) {
        double scale = tierScale(tier);
        switch (type) {
            case HELMET -> addDefenseHealth(bonuses, 8.0D, 28.0D, scale);
            case CHESTPLATE -> addDefenseHealth(bonuses, 18.0D, 65.0D, scale);
            case LEGGINGS -> addDefenseHealth(bonuses, 13.0D, 45.0D, scale);
            case BOOTS -> {
                addDefenseHealth(bonuses, 7.0D, 24.0D, scale);
                bonuses.add(bonus(AttributeTypes.MOVE_SPEED, percentByTier(tier, 4.0D, 5.0D, 7.0D)));
            }
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addShootingBaseArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                   ArmorType type,
                                                   int tier) {
        double scale = tierScale(tier);
        switch (type) {
            case HELMET -> addDefenseHealthMagicDefense(bonuses, 9.0D, 30.0D, 3.0D, scale);
            case CHESTPLATE -> addDefenseHealthMagicDefense(bonuses, 20.0D, 70.0D, 5.0D, scale);
            case LEGGINGS -> addDefenseHealthMagicDefense(bonuses, 14.0D, 50.0D, 4.0D, scale);
            case BOOTS -> {
                addDefenseHealthMagicDefense(bonuses, 8.0D, 26.0D, 2.0D, scale);
                bonuses.add(bonus(AttributeTypes.MOVE_SPEED, percentByTier(tier, 3.0D, 4.0D, 6.0D)));
            }
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addFirearmBaseArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                  ArmorType type,
                                                  int tier) {
        double scale = tierScale(tier);
        switch (type) {
            case HELMET -> addDefenseHealthMagicDefense(bonuses, 10.0D, 32.0D, 2.0D, scale);
            case CHESTPLATE -> addDefenseHealthMagicDefense(bonuses, 22.0D, 75.0D, 4.0D, scale);
            case LEGGINGS -> addDefenseHealthMagicDefense(bonuses, 15.0D, 52.0D, 3.0D, scale);
            case BOOTS -> {
                addDefenseHealthMagicDefense(bonuses, 8.0D, 28.0D, 2.0D, scale);
                bonuses.add(bonus(AttributeTypes.MOVE_SPEED, percentByTier(tier, 3.0D, 4.0D, 5.0D)));
            }
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addArcaneBaseArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                 ArmorType type,
                                                 int tier) {
        double scale = tierScale(tier);
        switch (type) {
            case HELMET -> addDefenseHealthManaMagicDefense(bonuses, 3.0D, 18.0D, 25.0D, 8.0D, scale);
            case CHESTPLATE -> addDefenseHealthManaMagicDefense(bonuses, 7.0D, 42.0D, 70.0D, 20.0D, scale);
            case LEGGINGS -> addDefenseHealthManaMagicDefense(bonuses, 5.0D, 30.0D, 45.0D, 14.0D, scale);
            case BOOTS -> {
                addDefenseHealthManaMagicDefense(bonuses, 3.0D, 16.0D, 25.0D, 7.0D, scale);
                bonuses.add(bonus(AttributeTypes.MOVE_SPEED, percentByTier(tier, 2.0D, 3.0D, 4.0D)));
            }
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addBalancedBaseArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                   ArmorType type,
                                                   int tier) {
        double scale = tierScale(tier);
        switch (type) {
            case HELMET -> addDefenseHealth(bonuses, 10.0D, 35.0D, scale);
            case CHESTPLATE -> addDefenseHealth(bonuses, 24.0D, 85.0D, scale);
            case LEGGINGS -> addDefenseHealth(bonuses, 17.0D, 60.0D, scale);
            case BOOTS -> {
                addDefenseHealth(bonuses, 9.0D, 30.0D, scale);
                bonuses.add(bonus(AttributeTypes.MOVE_SPEED, percentByTier(tier, 3.0D, 4.0D, 5.0D)));
            }
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addDefenseHealth(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                         double defense,
                                         double health,
                                         double scale) {
        bonuses.add(bonus(AttributeTypes.DEFENSE, rounded(defense, scale)));
        bonuses.add(bonus(AttributeTypes.MAX_HEALTH, rounded(health, scale)));
    }

    private static void addDefenseHealthMagicDefense(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                    double defense,
                                                    double health,
                                                    double magicDefense,
                                                    double scale) {
        addDefenseHealth(bonuses, defense, health, scale);
        bonuses.add(bonus(AttributeTypes.MAGIC_DEFENSE, rounded(magicDefense, scale)));
    }

    private static void addDefenseHealthManaMagicDefense(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                                        double defense,
                                                        double health,
                                                        double mana,
                                                        double magicDefense,
                                                        double scale) {
        addDefenseHealth(bonuses, defense, health, scale);
        bonuses.add(bonus(AttributeTypes.MAX_MANA, rounded(mana, scale)));
        bonuses.add(bonus(AttributeTypes.MAGIC_DEFENSE, rounded(magicDefense, scale)));
    }

    private static void addFlowArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                           PlayerClass playerClass,
                                           ArmorType type,
                                           int tier) {
        switch (safeBaseClass(playerClass)) {
            case WARRIOR -> addMeleeArmorBonuses(bonuses, type, tier);
            case ASSASSIN -> addStabbingArmorBonuses(bonuses, type, tier);
            case HUNTER -> addShootingArmorBonuses(bonuses, type, tier);
            case SPIRIT_GUNNER -> addFirearmArmorBonuses(bonuses, type, tier);
            case MAGE -> addArcaneArmorBonuses(bonuses, type, tier);
            default -> {
                // Unknown flow only receives the shared starter defenses.
            }
        }
    }

    private static void addMeleeArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                            ArmorType type,
                                            int tier) {
        switch (type) {
            case HELMET -> bonuses.add(bonus(AttributeTypes.STRENGTH, valueByTier(tier, 2.0D, 4.0D, 6.0D)));
            case CHESTPLATE -> bonuses.add(bonus(AttributeTypes.VITALITY, valueByTier(tier, 2.0D, 4.0D, 6.0D)));
            case LEGGINGS -> bonuses.add(bonus(AttributeTypes.MAX_STAMINA, valueByTier(tier, 30.0D, 60.0D, 100.0D)));
            case BOOTS -> bonuses.add(bonus(AttributeTypes.ATTACK_SPEED, percentByTier(tier, 2.0D, 4.0D, 6.0D)));
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addStabbingArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                               ArmorType type,
                                               int tier) {
        switch (type) {
            case HELMET -> bonuses.add(bonus(AttributeTypes.CRIT_RATE, percentByTier(tier, 3.0D, 5.0D, 8.0D)));
            case CHESTPLATE -> bonuses.add(bonus(AttributeTypes.AGILITY, valueByTier(tier, 3.0D, 5.0D, 8.0D)));
            case LEGGINGS -> bonuses.add(bonus(AttributeTypes.CRIT_DAMAGE, percentByTier(tier, 6.0D, 12.0D, 20.0D)));
            case BOOTS -> bonuses.add(bonus(AttributeTypes.MOVE_SPEED, percentByTier(tier, 2.0D, 3.0D, 5.0D)));
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addShootingArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                               ArmorType type,
                                               int tier) {
        switch (type) {
            case HELMET -> bonuses.add(bonus(AttributeTypes.LUCK, valueByTier(tier, 2.0D, 4.0D, 6.0D)));
            case CHESTPLATE -> bonuses.add(bonus(AttributeTypes.PHYSICAL_ATTACK, valueByTier(tier, 18.0D, 32.0D, 55.0D)));
            case LEGGINGS -> bonuses.add(bonus(AttributeTypes.BOW_DRAW_SPEED, percentByTier(tier, 5.0D, 9.0D, 15.0D)));
            case BOOTS -> bonuses.add(bonus(AttributeTypes.AGILITY, valueByTier(tier, 2.0D, 4.0D, 6.0D)));
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addFirearmArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                              ArmorType type,
                                              int tier) {
        switch (type) {
            case HELMET -> bonuses.add(bonus(AttributeTypes.CRIT_RATE, percentByTier(tier, 2.0D, 4.0D, 7.0D)));
            case CHESTPLATE -> bonuses.add(bonus(AttributeTypes.PHYSICAL_ATTACK, valueByTier(tier, 20.0D, 36.0D, 60.0D)));
            case LEGGINGS -> bonuses.add(bonus(AttributeTypes.LUCK, valueByTier(tier, 2.0D, 4.0D, 6.0D)));
            case BOOTS -> bonuses.add(bonus(AttributeTypes.COOLDOWN_REDUCTION, percentByTier(tier, 2.0D, 3.0D, 5.0D)));
            default -> {
                // No matching armor part.
            }
        }
    }

    private static void addArcaneArmorBonuses(List<FixedEquipmentBonusHelper.Bonus> bonuses,
                                             ArmorType type,
                                             int tier) {
        switch (type) {
            case HELMET -> bonuses.add(bonus(AttributeTypes.INTELLIGENCE, valueByTier(tier, 2.0D, 4.0D, 6.0D)));
            case CHESTPLATE -> bonuses.add(bonus(AttributeTypes.MAGIC_ATTACK, valueByTier(tier, 20.0D, 36.0D, 62.0D)));
            case LEGGINGS -> bonuses.add(bonus(AttributeTypes.MAX_MANA, valueByTier(tier, 45.0D, 80.0D, 130.0D)));
            case BOOTS -> bonuses.add(bonus(AttributeTypes.COOLDOWN_REDUCTION, percentByTier(tier, 2.0D, 4.0D, 6.0D)));
            default -> {
                // No matching armor part.
            }
        }
    }

    private static ItemStack weapon(PlayerClass playerClass) {
        return switch (safeBaseClass(playerClass)) {
            case WARRIOR -> gear(new ItemStack(ModItems.RIFT_JUDICATOR.get()), playerClass, weaponPartName(),
                    bonus(AttributeTypes.PHYSICAL_ATTACK, 75.0D),
                    bonus(AttributeTypes.ATTACK_SPEED, 5.0D),
                    bonus(AttributeTypes.STRENGTH, 3.0D),
                    bonus(AttributeTypes.MAX_HEALTH, 40.0D));
            case ASSASSIN -> gear(new ItemStack(ModItems.SHADOWSTEP_DAGGER.get()), playerClass, weaponPartName(),
                    bonus(AttributeTypes.PHYSICAL_ATTACK, 60.0D),
                    bonus(AttributeTypes.CRIT_RATE, 6.0D),
                    bonus(AttributeTypes.CRIT_DAMAGE, 10.0D),
                    bonus(AttributeTypes.AGILITY, 3.0D));
            case HUNTER -> gear(new ItemStack(ModItems.STARFALL_HUNTER_BOW.get()), playerClass, weaponPartName(),
                    bonus(AttributeTypes.PHYSICAL_ATTACK, 65.0D),
                    bonus(AttributeTypes.BOW_DRAW_SPEED, 8.0D),
                    bonus(AttributeTypes.CRIT_RATE, 4.0D),
                    bonus(AttributeTypes.AGILITY, 2.0D),
                    bonus(AttributeTypes.LUCK, 2.0D));
            case SPIRIT_GUNNER -> gear(new ItemStack(FirearmItems.SPIRIT_RIFLE.get()), playerClass, weaponPartName(),
                    bonus(AttributeTypes.PHYSICAL_ATTACK, 68.0D),
                    bonus(AttributeTypes.CRIT_RATE, 4.0D),
                    bonus(AttributeTypes.AGILITY, 3.0D),
                    bonus(AttributeTypes.LUCK, 2.0D));
            case MAGE -> gear(new ItemStack(ModItems.APPRENTICE_STAFF.get()), playerClass, weaponPartName(),
                    bonus(AttributeTypes.MAGIC_ATTACK, 75.0D),
                    bonus(AttributeTypes.MAX_MANA, 90.0D),
                    bonus(AttributeTypes.COOLDOWN_REDUCTION, 5.0D),
                    bonus(AttributeTypes.INTELLIGENCE, 3.0D));
            default -> ItemStack.EMPTY;
        };
    }

    private static ItemStack gear(ItemStack stack, PlayerClass playerClass, Component partName,
                                  FixedEquipmentBonusHelper.Bonus... bonuses) {
        if (stack.isEmpty()) {
            return stack;
        }

        int tier = starterTier(playerClass);
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable(
                "item.yichederrpg.class_starter_equipment.name",
                EquipmentProgression.stageName(tier),
                flowName(playerClass),
                partName
        ).withStyle(ChatFormatting.AQUA));
        RpgItemDataBridge.set(stack, ModDataComponents.IS_RPG_EQUIPMENT, true);
        RpgItemDataBridge.set(stack, ModDataComponents.RARITY, starterRarity(playerClass).ordinal());
        RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_LEVEL, STARTER_LEVEL);
        EquipmentProgression.setTier(stack, tier);
        RpgItemDataBridge.set(stack, ModDataComponents.REFINE_LEVEL, STARTER_REFINE_LEVEL);
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ID, EquipmentProgression.classStarterSetId(playerClass));
        RpgItemDataBridge.set(stack, ModDataComponents.SET_MATERIAL, starterMaterial(playerClass).id());
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ARCHETYPE, EquipmentSetHelper.SetArchetype.VITALITY.id());
        EquipmentProfileHelper.ensureProfile(stack);
        FixedEquipmentBonusHelper.setBonuses(stack, bonuses);
        return stack;
    }

    private static Component partName(ArmorType type) {
        return Component.translatable("item.yichederrpg.class_starter_equipment.part." + partId(type));
    }

    private static Component weaponPartName() {
        return Component.translatable("item.yichederrpg.class_starter_equipment.part.weapon");
    }

    private static String partId(ArmorType type) {
        return switch (type) {
            case HELMET -> "helmet";
            case CHESTPLATE -> "chestplate";
            case LEGGINGS -> "leggings";
            case BOOTS -> "boots";
            default -> "armor";
        };
    }

    private static int starterTier(PlayerClass playerClass) {
        PlayerClass safeClass = playerClass == null ? PlayerClass.NONE : playerClass;
        return Math.max(EquipmentProgression.FIRST_JOB_TIER, safeClass.tier());
    }

    private static double tierScale(int tier) {
        return switch (tier) {
            case EquipmentProgression.SECOND_JOB_TIER -> 1.65D;
            case EquipmentProgression.THIRD_JOB_TIER -> 2.35D;
            default -> 1.0D;
        };
    }

    private static double rounded(double baseValue, double scale) {
        return Math.round(baseValue * scale);
    }

    private static double valueByTier(int tier, double firstJobValue, double secondJobValue, double thirdJobValue) {
        return switch (tier) {
            case EquipmentProgression.SECOND_JOB_TIER -> secondJobValue;
            case EquipmentProgression.THIRD_JOB_TIER -> thirdJobValue;
            default -> firstJobValue;
        };
    }

    private static double percentByTier(int tier, double firstJobValue, double secondJobValue, double thirdJobValue) {
        return valueByTier(tier, firstJobValue, secondJobValue, thirdJobValue);
    }

    private static PlayerClass safeBaseClass(PlayerClass playerClass) {
        PlayerClass safeClass = playerClass == null ? PlayerClass.NONE : playerClass;
        return safeClass.baseClass();
    }

    private static String flowId(PlayerClass playerClass) {
        return switch (safeBaseClass(playerClass)) {
            case WARRIOR -> "melee";
            case ASSASSIN -> "stabbing";
            case HUNTER -> "shooting";
            case SPIRIT_GUNNER -> "firearm";
            case MAGE -> "arcane";
            default -> "universal";
        };
    }

    private static Rarity starterRarity(PlayerClass playerClass) {
        if (playerClass != null && playerClass.isThirdJob()) {
            return Rarity.EPIC;
        }
        if (playerClass != null && playerClass.isSecondJob()) {
            return Rarity.RARE;
        }
        return Rarity.UNCOMMON;
    }

    private static EquipmentSetHelper.SetMaterial starterMaterial(PlayerClass playerClass) {
        if (playerClass != null && playerClass.isThirdJob()) {
            return EquipmentSetHelper.SetMaterial.NETHERITE;
        }
        if (playerClass != null && playerClass.isSecondJob()) {
            return EquipmentSetHelper.SetMaterial.DIAMOND;
        }
        return EquipmentSetHelper.SetMaterial.IRON;
    }

    public enum StarterFlow {
        MELEE("melee"),
        STABBING("stabbing"),
        SHOOTING("shooting"),
        FIREARM("firearm"),
        ARCANE("arcane");

        private final String id;

        StarterFlow(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public PlayerClass classForTier(int tier) {
            int safeTier = Math.max(1, Math.min(3, tier));
            return switch (this) {
                case MELEE -> switch (safeTier) {
                    case 2 -> PlayerClass.SWORD_GUARD;
                    case 3 -> PlayerClass.SWORD_SAINT;
                    default -> PlayerClass.WARRIOR;
                };
                case STABBING -> switch (safeTier) {
                    case 2 -> PlayerClass.SHADOW_BLADE;
                    case 3 -> PlayerClass.SHADOW_DANCER;
                    default -> PlayerClass.ASSASSIN;
                };
                case SHOOTING -> switch (safeTier) {
                    case 2 -> PlayerClass.RANGER;
                    case 3 -> PlayerClass.WIND_MARKSMAN;
                    default -> PlayerClass.HUNTER;
                };
                case FIREARM -> switch (safeTier) {
                    case 2 -> PlayerClass.SPIRIT_BULLET_EXPERT;
                    case 3 -> PlayerClass.SPIRIT_GUN_JUDICATOR;
                    default -> PlayerClass.SPIRIT_GUNNER;
                };
                case ARCANE -> switch (safeTier) {
                    case 2 -> PlayerClass.ARCANIST;
                    case 3 -> PlayerClass.ARCHMAGE;
                    default -> PlayerClass.MAGE;
                };
            };
        }

        public static StarterFlow fromId(String id) {
            if (id == null || id.isBlank()) {
                return null;
            }
            for (StarterFlow flow : values()) {
                if (flow.id.equalsIgnoreCase(id)) {
                    return flow;
                }
            }
            return null;
        }

        public static List<String> ids() {
            List<String> ids = new ArrayList<>();
            for (StarterFlow flow : values()) {
                ids.add(flow.id);
            }
            return List.copyOf(ids);
        }
    }
}
