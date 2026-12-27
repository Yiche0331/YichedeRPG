package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.Affix;
import com.yichede.yichederrpg.api.equipment.AffixInstance;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

public final class RiftGuardianWeaponHelper {
    public static final String RIFT_JUDICATOR = "rift_judicator";
    public static final String VOID_FAULT_AXE = "void_fault_axe";
    public static final String STARFALL_HUNTER_BOW = "starfall_hunter_bow";
    public static final String RIFT_JUDGMENT_CROSSBOW = "rift_judgment_crossbow";
    public static final String ABYSS_ECHO_TRIDENT = "abyss_echo_trident";
    public static final String GATEBREAKER_MACE = "gatebreaker_mace";
    public static final String SHADOWSTEP_DAGGER = "shadowstep_dagger";
    public static final String VENOMFANG_DAGGER = "venomfang_dagger";
    public static final String BLOODTRACE_DUALBLADE = "bloodtrace_dualblade";
    public static final String NIGHTCROW_DAGGER = "nightcrow_dagger";
    public static final String SOULBREAKER_STILETTO = "soulbreaker_stiletto";
    public static final String PHANTOM_FANG_DAGGER = "phantom_fang_dagger";
    public static final String APPRENTICE_STAFF = "apprentice_staff";
    public static final String PYROCORE_STAFF = "pyrocore_staff";
    public static final String THUNDERCALL_STAFF = "thundercall_staff";
    public static final String FROSTSTAR_STAFF = "froststar_staff";
    public static final String TEMPEST_STAFF = "tempest_staff";
    public static final String ASTRAL_STAFF = "astral_staff";
    public static final String MYRIAD_TRIBULATION_SWORD = "myriad_tribulation_sword";
    public static final String WORLDBREAKER_AXE = "worldbreaker_axe";
    public static final String PHANTOM_TWIN_DAGGERS = "phantom_twin_daggers";
    public static final String HEAVENSTRING_BOW = "heavenstring_bow";
    public static final String STARPATH_SPIRIT_GUN = "starpath_spirit_gun";
    public static final String MYRIAD_ARCANE_STAFF = "myriad_arcane_staff";

    private static final Set<String> ASSASSIN_DAGGERS = Set.of(
            SHADOWSTEP_DAGGER,
            VENOMFANG_DAGGER,
            BLOODTRACE_DUALBLADE,
            NIGHTCROW_DAGGER,
            SOULBREAKER_STILETTO,
            PHANTOM_FANG_DAGGER,
            PHANTOM_TWIN_DAGGERS
    );

    private static final Set<String> SPELL_STAFFS = Set.of(
            APPRENTICE_STAFF,
            PYROCORE_STAFF,
            THUNDERCALL_STAFF,
            FROSTSTAR_STAFF,
            TEMPEST_STAFF,
            ASTRAL_STAFF,
            MYRIAD_ARCANE_STAFF
    );

    private static final Set<String> WORLD_BOSS_WEAPONS = Set.of(
            MYRIAD_TRIBULATION_SWORD,
            WORLDBREAKER_AXE,
            PHANTOM_TWIN_DAGGERS,
            HEAVENSTRING_BOW,
            STARPATH_SPIRIT_GUN,
            MYRIAD_ARCANE_STAFF
    );

    private static final List<Definition> DEFINITIONS = List.of(
            new Definition(RIFT_JUDICATOR, ModItems.RIFT_JUDICATOR),
            new Definition(VOID_FAULT_AXE, ModItems.VOID_FAULT_AXE),
            new Definition(STARFALL_HUNTER_BOW, ModItems.STARFALL_HUNTER_BOW),
            new Definition(RIFT_JUDGMENT_CROSSBOW, ModItems.RIFT_JUDGMENT_CROSSBOW),
            new Definition(ABYSS_ECHO_TRIDENT, ModItems.ABYSS_ECHO_TRIDENT),
            new Definition(GATEBREAKER_MACE, ModItems.GATEBREAKER_MACE),
            new Definition(SHADOWSTEP_DAGGER, ModItems.SHADOWSTEP_DAGGER),
            new Definition(VENOMFANG_DAGGER, ModItems.VENOMFANG_DAGGER),
            new Definition(BLOODTRACE_DUALBLADE, ModItems.BLOODTRACE_DUALBLADE),
            new Definition(NIGHTCROW_DAGGER, ModItems.NIGHTCROW_DAGGER),
            new Definition(SOULBREAKER_STILETTO, ModItems.SOULBREAKER_STILETTO),
            new Definition(PHANTOM_FANG_DAGGER, ModItems.PHANTOM_FANG_DAGGER),
            new Definition(APPRENTICE_STAFF, ModItems.APPRENTICE_STAFF),
            new Definition(PYROCORE_STAFF, ModItems.PYROCORE_STAFF),
            new Definition(THUNDERCALL_STAFF, ModItems.THUNDERCALL_STAFF),
            new Definition(FROSTSTAR_STAFF, ModItems.FROSTSTAR_STAFF),
            new Definition(TEMPEST_STAFF, ModItems.TEMPEST_STAFF),
            new Definition(ASTRAL_STAFF, ModItems.ASTRAL_STAFF),
            new Definition(MYRIAD_TRIBULATION_SWORD, ModItems.MYRIAD_TRIBULATION_SWORD),
            new Definition(WORLDBREAKER_AXE, ModItems.WORLDBREAKER_AXE),
            new Definition(PHANTOM_TWIN_DAGGERS, ModItems.PHANTOM_TWIN_DAGGERS),
            new Definition(HEAVENSTRING_BOW, ModItems.HEAVENSTRING_BOW),
            new Definition(STARPATH_SPIRIT_GUN, FirearmItems.STARPATH_SPIRIT_GUN),
            new Definition(MYRIAD_ARCANE_STAFF, ModItems.MYRIAD_ARCANE_STAFF)
    );

    private RiftGuardianWeaponHelper() {
    }

    public static ItemStack createRandomWeapon(Random random, int equipmentLevel) {
        Definition definition = DEFINITIONS.get(random.nextInt(DEFINITIONS.size()));
        return createWeapon(definition, random, EquipmentLevelHelper.clampLevel(equipmentLevel));
    }

    public static ItemStack createWeapon(String id, Random random, int equipmentLevel) {
        return getDefinition(id)
                .map(definition -> createWeapon(definition, random, EquipmentLevelHelper.clampLevel(equipmentLevel)))
                .orElse(ItemStack.EMPTY);
    }

    public static Optional<Definition> getDefinition(String id) {
        return DEFINITIONS.stream()
                .filter(definition -> definition.id().equals(id))
                .findFirst();
    }

    public static boolean isAssassinDagger(ItemStack stack) {
        return ASSASSIN_DAGGERS.contains(getWeaponId(stack));
    }

    public static boolean isSpellStaff(ItemStack stack) {
        return SPELL_STAFFS.contains(getWeaponId(stack));
    }

    public static boolean usesDedicatedLevelBonus(ItemStack stack) {
        String id = getWeaponId(stack);
        return ASSASSIN_DAGGERS.contains(id) || SPELL_STAFFS.contains(id) || WORLD_BOSS_WEAPONS.contains(id);
    }

    public static boolean isWorldBossWeapon(ItemStack stack) {
        return WORLD_BOSS_WEAPONS.contains(getWeaponId(stack));
    }

    public static String getWeaponId(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID, "");
    }

    public static List<AttributeBonus> getIntrinsicBonuses(ItemStack stack, int level) {
        return getIntrinsicBonuses(getWeaponId(stack), level);
    }

    public static List<AttributeBonus> getIntrinsicBonuses(String id, int level) {
        int effectiveLevel = EquipmentLevelHelper.clampLevel(level);
        return switch (id) {
            case SHADOWSTEP_DAGGER -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.05D),
                    bonus(AttributeTypes.CRIT_RATE, 4.0D + effectiveLevel * 0.04D),
                    bonus(AttributeTypes.MOVE_SPEED, 3.0D + effectiveLevel * 0.02D)
            );
            case VENOMFANG_DAGGER -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel),
                    bonus(AttributeTypes.CRIT_DAMAGE, 10.0D + effectiveLevel * 0.06D),
                    bonus(AttributeTypes.PHYSICAL_PENETRATION, 4.0D + effectiveLevel * 0.04D)
            );
            case BLOODTRACE_DUALBLADE -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.10D),
                    bonus(AttributeTypes.ATTACK_SPEED, 5.0D + effectiveLevel * 0.04D),
                    bonus(AttributeTypes.PHYSICAL_PENETRATION, 3.0D + effectiveLevel * 0.03D)
            );
            case NIGHTCROW_DAGGER -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 0.95D),
                    bonus(AttributeTypes.EVASION_RATE, 4.0D + effectiveLevel * 0.05D),
                    bonus(AttributeTypes.CRIT_RATE, 3.0D + effectiveLevel * 0.03D)
            );
            case SOULBREAKER_STILETTO -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.20D),
                    bonus(AttributeTypes.PHYSICAL_PENETRATION, 7.0D + effectiveLevel * 0.05D),
                    bonus(AttributeTypes.CRIT_DAMAGE, 8.0D + effectiveLevel * 0.05D)
            );
            case PHANTOM_FANG_DAGGER -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.15D),
                    bonus(AttributeTypes.CRIT_RATE, 5.0D + effectiveLevel * 0.05D),
                    bonus(AttributeTypes.CRIT_DAMAGE, 12.0D + effectiveLevel * 0.06D),
                    bonus(AttributeTypes.MOVE_SPEED, 2.0D + effectiveLevel * 0.02D)
            );
            case APPRENTICE_STAFF -> List.of(
                    bonus(AttributeTypes.MAGIC_ATTACK, effectiveLevel * 1.40D),
                    bonus(AttributeTypes.MAX_MANA, 20.0D + effectiveLevel * 0.50D),
                    bonus(AttributeTypes.COOLDOWN_REDUCTION, 2.0D + effectiveLevel * 0.02D)
            );
            case PYROCORE_STAFF -> List.of(
                    bonus(AttributeTypes.MAGIC_ATTACK, effectiveLevel * 1.65D),
                    bonus(AttributeTypes.MAX_MANA, 15.0D + effectiveLevel * 0.40D),
                    bonus(AttributeTypes.MAGIC_PENETRATION, 4.0D + effectiveLevel * 0.03D)
            );
            case THUNDERCALL_STAFF -> List.of(
                    bonus(AttributeTypes.MAGIC_ATTACK, effectiveLevel * 1.55D),
                    bonus(AttributeTypes.COOLDOWN_REDUCTION, 4.0D + effectiveLevel * 0.03D),
                    bonus(AttributeTypes.CRIT_RATE, 2.0D + effectiveLevel * 0.03D)
            );
            case FROSTSTAR_STAFF -> List.of(
                    bonus(AttributeTypes.MAGIC_ATTACK, effectiveLevel * 1.50D),
                    bonus(AttributeTypes.MAX_MANA, 25.0D + effectiveLevel * 0.60D),
                    bonus(AttributeTypes.MAGIC_PENETRATION, 3.0D + effectiveLevel * 0.03D)
            );
            case TEMPEST_STAFF -> List.of(
                    bonus(AttributeTypes.MAGIC_ATTACK, effectiveLevel * 1.45D),
                    bonus(AttributeTypes.COOLDOWN_REDUCTION, 5.0D + effectiveLevel * 0.04D),
                    bonus(AttributeTypes.MOVE_SPEED, 2.0D + effectiveLevel * 0.02D)
            );
            case ASTRAL_STAFF -> List.of(
                    bonus(AttributeTypes.MAGIC_ATTACK, effectiveLevel * 1.75D),
                    bonus(AttributeTypes.MAX_MANA, 30.0D + effectiveLevel * 0.80D),
                    bonus(AttributeTypes.COOLDOWN_REDUCTION, 4.0D + effectiveLevel * 0.03D),
                    bonus(AttributeTypes.MAGIC_PENETRATION, 4.0D + effectiveLevel * 0.04D)
            );
            case MYRIAD_TRIBULATION_SWORD -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.80D),
                    bonus(AttributeTypes.CRIT_RATE, 6.0D + effectiveLevel * 0.04D),
                    bonus(AttributeTypes.CRIT_DAMAGE, 14.0D + effectiveLevel * 0.06D)
            );
            case WORLDBREAKER_AXE -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 2.05D),
                    bonus(AttributeTypes.PHYSICAL_PENETRATION, 9.0D + effectiveLevel * 0.05D),
                    bonus(AttributeTypes.STRENGTH, 4.0D + effectiveLevel * 0.025D)
            );
            case PHANTOM_TWIN_DAGGERS -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.55D),
                    bonus(AttributeTypes.CRIT_RATE, 8.0D + effectiveLevel * 0.05D),
                    bonus(AttributeTypes.ATTACK_SPEED, 7.0D + effectiveLevel * 0.04D),
                    bonus(AttributeTypes.MOVE_SPEED, 3.0D + effectiveLevel * 0.02D)
            );
            case HEAVENSTRING_BOW -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.65D),
                    bonus(AttributeTypes.BOW_DRAW_SPEED, 9.0D + effectiveLevel * 0.04D),
                    bonus(AttributeTypes.CRIT_RATE, 5.0D + effectiveLevel * 0.04D)
            );
            case STARPATH_SPIRIT_GUN -> List.of(
                    bonus(AttributeTypes.PHYSICAL_ATTACK, effectiveLevel * 1.70D),
                    bonus(AttributeTypes.PHYSICAL_PENETRATION, 7.0D + effectiveLevel * 0.045D),
                    bonus(AttributeTypes.CRIT_RATE, 5.0D + effectiveLevel * 0.035D)
            );
            case MYRIAD_ARCANE_STAFF -> List.of(
                    bonus(AttributeTypes.MAGIC_ATTACK, effectiveLevel * 1.95D),
                    bonus(AttributeTypes.MAX_MANA, 40.0D + effectiveLevel * 0.90D),
                    bonus(AttributeTypes.COOLDOWN_REDUCTION, 6.0D + effectiveLevel * 0.035D),
                    bonus(AttributeTypes.MAGIC_PENETRATION, 6.0D + effectiveLevel * 0.04D)
            );
            default -> List.of();
        };
    }

    private static AttributeBonus bonus(String attributeId, double value) {
        return new AttributeBonus(attributeId, value);
    }

    private static ItemStack createWeapon(Definition definition, Random random, int equipmentLevel) {
        ItemStack stack = new ItemStack(definition.item().get());
        RpgItemDataBridge.set(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID, definition.id());
        EquipmentSetHelper.clearSet(stack);
        initializeLegendaryEquipment(stack, random, equipmentLevel,
                Component.translatable(definition.nameKey()).withStyle(ChatFormatting.GOLD));
        return stack;
    }

    public static void initializeLegendaryEquipment(ItemStack stack, Random random, int equipmentLevel, Component name) {
        int clampedLevel = EquipmentLevelHelper.setLevel(stack, equipmentLevel);
        RpgItemDataBridge.set(stack, ModDataComponents.RARITY, Rarity.LEGENDARY.ordinal());
        RpgItemDataBridge.set(stack, ModDataComponents.IS_RPG_EQUIPMENT, true);
        EquipmentProfileHelper.ensureProfile(stack);
        com.yichede.yichederrpg.platform.RpgVanillaItemDataBridge.setCustomName(stack, name);

        RPGSystemAPI.getEquipmentAPI().ifPresent(api -> {
            api.setRarity(stack, Rarity.LEGENDARY);
            addRandomLegendaryAffixes(api, stack, random, clampedLevel);
        });
    }

    private static void addRandomLegendaryAffixes(IEquipmentAPI api, ItemStack stack, Random random, int equipmentLevel) {
        api.clearAffixes(stack);
        EquipmentType type = api.getEquipmentType(stack);
        List<Affix> pool = new ArrayList<>(api.getAllAffixes().stream()
                .filter(affix -> affix.canApplyTo(stack, type, Rarity.LEGENDARY))
                .filter(affix -> equipmentLevel >= affix.getMinimumEquipLevel())
                .toList());
        Collections.shuffle(pool, random);

        int targetCount = 2 + random.nextInt(3);
        for (Affix affix : pool) {
            if (api.getAffixes(stack).size() >= targetCount) {
                break;
            }
            double bonusPercent = calculateBonusPercent(affix, equipmentLevel);
            api.addAffix(stack, AffixInstance.random(affix, equipmentLevel, bonusPercent));
        }
        api.setRarity(stack, Rarity.LEGENDARY);
    }

    private static double calculateBonusPercent(Affix affix, int equipmentLevel) {
        int baseLevel = Math.max(1, affix.getMinimumEquipLevel());
        int levelDelta = Math.max(0, equipmentLevel - baseLevel);
        return levelDelta * (RPGConfig.INSTANCE.bonusPercentPerEquipLevel.get() + affix.getExtraPercentPerLevel());
    }

    public record Definition(String id, Supplier<? extends Item> item) {
        public String nameKey() {
            return WORLD_BOSS_WEAPONS.contains(id)
                    ? "item.yichederrpg." + id
                    : "item.yichederrpg.rift_guardian_weapon." + id;
        }

        public String tooltipKey() {
            return WORLD_BOSS_WEAPONS.contains(id)
                    ? "tooltip.yichederrpg.world_boss_weapon." + id
                    : "tooltip.yichederrpg.rift_guardian_weapon." + id;
        }
    }

    public record AttributeBonus(String attributeId, double value) {
    }
}
