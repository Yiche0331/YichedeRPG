package com.yichede.yichederrpg.registry;

import com.mojang.serialization.Codec;
import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

import java.util.List;
import java.util.function.Supplier;

@SuppressWarnings("nullness")
public class ModDataComponents {
    
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, YiCheDeRPG.MOD_ID);

    public static final Supplier<DataComponentType<SimpleFluidContent>> SPIRIT_FLUID_CONTENT = DATA_COMPONENTS.registerComponentType(
            "spirit_fluid_content",
            builder -> builder
                    .persistent(SimpleFluidContent.CODEC)
                    .networkSynchronized(SimpleFluidContent.STREAM_CODEC));
    
    public static final Supplier<DataComponentType<Integer>> RARITY = DATA_COMPONENTS.registerComponentType(
            "rarity",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));
    
    public static final Supplier<DataComponentType<Integer>> REFINE_LEVEL = DATA_COMPONENTS.registerComponentType(
            "refine_level",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));
    
    public static final Supplier<DataComponentType<List<String>>> AFFIXES = DATA_COMPONENTS.registerComponentType(
            "affixes",
            builder -> builder
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));
    
    public static final Supplier<DataComponentType<List<Double>>> AFFIX_VALUES = DATA_COMPONENTS.registerComponentType(
            "affix_values",
            builder -> builder
                    .persistent(Codec.DOUBLE.listOf())
                    .networkSynchronized(ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list())));
    
    public static final Supplier<DataComponentType<String>> SKILL_ID = DATA_COMPONENTS.registerComponentType(
            "skill_id",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<String>> SKILL_RUNE_ID = DATA_COMPONENTS.registerComponentType(
            "skill_rune_id",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<Integer>> FIVE_DOMAIN_RUNE_REWARD_LEVEL = DATA_COMPONENTS.registerComponentType(
            "five_domain_rune_reward_level",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Integer>> SKILL_TALISMAN_LEVEL = DATA_COMPONENTS.registerComponentType(
            "skill_talisman_level",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Integer>> SKILL_TALISMAN_USES = DATA_COMPONENTS.registerComponentType(
            "skill_talisman_uses",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));
    
    public static final Supplier<DataComponentType<Boolean>> IS_RPG_EQUIPMENT = DATA_COMPONENTS.registerComponentType(
            "is_rpg_equipment",
            builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final Supplier<DataComponentType<Boolean>> EXTERNAL_BRIDGED = DATA_COMPONENTS.registerComponentType(
            "external_bridged",
            builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final Supplier<DataComponentType<String>> SET_MATERIAL = DATA_COMPONENTS.registerComponentType(
            "set_material",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<String>> SET_ARCHETYPE = DATA_COMPONENTS.registerComponentType(
            "set_archetype",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<String>> EQUIPMENT_PRIMARY_AFFINITY = DATA_COMPONENTS.registerComponentType(
            "equipment_primary_affinity",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<String>> EQUIPMENT_SECONDARY_AFFINITY = DATA_COMPONENTS.registerComponentType(
            "equipment_secondary_affinity",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<String>> EQUIPMENT_PROFILE = DATA_COMPONENTS.registerComponentType(
            "equipment_profile",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<String>> SET_ID = DATA_COMPONENTS.registerComponentType(
            "set_id",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<Integer>> EQUIPMENT_LEVEL = DATA_COMPONENTS.registerComponentType(
            "equipment_level",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Integer>> EQUIPMENT_TIER = DATA_COMPONENTS.registerComponentType(
            "equipment_tier",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<String>> REQUIRED_CLASS = DATA_COMPONENTS.registerComponentType(
            "required_class",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<List<String>>> FIXED_BONUS_IDS = DATA_COMPONENTS.registerComponentType(
            "fixed_bonus_ids",
            builder -> builder
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<List<Double>>> FIXED_BONUS_VALUES = DATA_COMPONENTS.registerComponentType(
            "fixed_bonus_values",
            builder -> builder
                    .persistent(Codec.DOUBLE.listOf())
                    .networkSynchronized(ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<String>> RIFT_GUARDIAN_WEAPON_ID = DATA_COMPONENTS.registerComponentType(
            "rift_guardian_weapon_id",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<List<Integer>>> AFFIX_TIERS = DATA_COMPONENTS.registerComponentType(
            "affix_tiers",
            builder -> builder
                    .persistent(Codec.INT.listOf())
                    .networkSynchronized(ByteBufCodecs.INT.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<List<Double>>> AFFIX_BONUS_PERCENTS = DATA_COMPONENTS.registerComponentType(
            "affix_bonus_percents",
            builder -> builder
                    .persistent(Codec.DOUBLE.listOf())
                    .networkSynchronized(ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<List<Boolean>>> AFFIX_LOCKED = DATA_COMPONENTS.registerComponentType(
            "affix_locked",
            builder -> builder
                    .persistent(Codec.BOOL.listOf())
                    .networkSynchronized(ByteBufCodecs.BOOL.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<Integer>> POTENTIAL_TIER = DATA_COMPONENTS.registerComponentType(
            "potential_tier",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<List<String>>> POTENTIAL_IDS = DATA_COMPONENTS.registerComponentType(
            "potential_ids",
            builder -> builder
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<List<Double>>> POTENTIAL_VALUES = DATA_COMPONENTS.registerComponentType(
            "potential_values",
            builder -> builder
                    .persistent(Codec.DOUBLE.listOf())
                    .networkSynchronized(ByteBufCodecs.DOUBLE.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<Boolean>> ELYTRA_FUSED = DATA_COMPONENTS.registerComponentType(
            "elytra_fused",
            builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final Supplier<DataComponentType<Integer>> LIGHT_CHARM_REMAINING_SECONDS = DATA_COMPONENTS.registerComponentType(
            "light_charm_remaining_seconds",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Integer>> LOTTERY_DRAW_ID = DATA_COMPONENTS.registerComponentType(
            "lottery_draw_id",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<List<Integer>>> LOTTERY_NUMBERS = DATA_COMPONENTS.registerComponentType(
            "lottery_numbers",
            builder -> builder
                    .persistent(Codec.INT.listOf())
                    .networkSynchronized(ByteBufCodecs.INT.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<String>> LOTTERY_TICKET_ID = DATA_COMPONENTS.registerComponentType(
            "lottery_ticket_id",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final Supplier<DataComponentType<List<Integer>>> LOTTERY_WINNING_NUMBERS = DATA_COMPONENTS.registerComponentType(
            "lottery_winning_numbers",
            builder -> builder
                    .persistent(Codec.INT.listOf())
                    .networkSynchronized(ByteBufCodecs.INT.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<Integer>> LOTTERY_HITS = DATA_COMPONENTS.registerComponentType(
            "lottery_hits",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Boolean>> LOTTERY_CLOSED = DATA_COMPONENTS.registerComponentType(
            "lottery_closed",
            builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final Supplier<DataComponentType<Integer>> ALCHEMY_QUALITY = DATA_COMPONENTS.registerComponentType(
            "alchemy_quality",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Integer>> ALCHEMY_PATTERN = DATA_COMPONENTS.registerComponentType(
            "alchemy_pattern",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Integer>> CHAOS_GOURD_NUTRIENTS = DATA_COMPONENTS.registerComponentType(
            "chaos_gourd_nutrients",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<List<ItemStack>>> HERB_STORAGE_ITEMS = DATA_COMPONENTS.registerComponentType(
            "herb_storage_items",
            builder -> builder
                    .persistent(ItemStack.OPTIONAL_CODEC.listOf())
                    .networkSynchronized(ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<Integer>> HERB_STORAGE_TIER = DATA_COMPONENTS.registerComponentType(
            "herb_storage_tier",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<List<ItemStack>>> PILL_FORMULA_STORAGE_ITEMS = DATA_COMPONENTS.registerComponentType(
            "pill_formula_storage_items",
            builder -> builder
                    .persistent(ItemStack.OPTIONAL_CODEC.listOf())
                    .networkSynchronized(ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<Integer>> PILL_FORMULA_STORAGE_TIER = DATA_COMPONENTS.registerComponentType(
            "pill_formula_storage_tier",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<List<ItemStack>>> SPACE_RING_ITEMS = DATA_COMPONENTS.registerComponentType(
            "space_ring_items",
            builder -> builder
                    .persistent(ItemStack.OPTIONAL_CODEC.listOf())
                    .networkSynchronized(ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<Integer>> SPACE_RING_TIER = DATA_COMPONENTS.registerComponentType(
            "space_ring_tier",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<List<ItemStack>>> QUIVER_ITEMS = DATA_COMPONENTS.registerComponentType(
            "quiver_items",
            builder -> builder
                    .persistent(ItemStack.OPTIONAL_CODEC.listOf())
                    .networkSynchronized(ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list())));

    public static final Supplier<DataComponentType<Integer>> QUIVER_SOURCE_INVENTORY_SLOT = DATA_COMPONENTS.registerComponentType(
            "quiver_source_inventory_slot",
            builder -> builder
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Integer>> QUIVER_SOURCE_SLOT = DATA_COMPONENTS.registerComponentType(
            "quiver_source_slot",
            builder -> builder
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<Boolean>> SPIRIT_MAIN_REPAIR_COMMISSION = DATA_COMPONENTS.registerComponentType(
            "spirit_main_repair_commission",
            builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final Supplier<DataComponentType<Boolean>> SPIRIT_MAIN_REPAIR_COMMISSION_REPAIRED = DATA_COMPONENTS.registerComponentType(
            "spirit_main_repair_commission_repaired",
            builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));
}
