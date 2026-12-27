package com.yichede.yichederrpg.alchemy;

import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class AlchemyRecipeRegistry {
    private static final Map<AlchemyPillType, AlchemyRecipe> RECIPES = new EnumMap<>(AlchemyPillType.class);

    static {
        register(AlchemyPillType.REJUVENATION, 40, entry(ModItems.BLOODBUD_HERB.get(), 2), entry(ModItems.SPIRITROOT_HERB.get(), 1), entry(ModItems.HERB_ESSENCE.get(), 1), entry(ModItems.WHEAT_SPIRIT_POWDER.get(), 1));
        register(AlchemyPillType.MANA_RETURN, 40, entry(ModItems.MANADEW_FLOWER.get(), 2), entry(ModItems.SPIRITROOT_HERB.get(), 1), entry(ModItems.HERB_ESSENCE.get(), 1), entry(ModItems.WHEAT_SPIRIT_POWDER.get(), 1));
        register(AlchemyPillType.VIGOR_RETURN, 40, entry(ModItems.WINDBREATH_HERB.get(), 2), entry(ModItems.SPIRITROOT_HERB.get(), 1), entry(ModItems.HERB_ESSENCE.get(), 1), entry(ModItems.POTATO_STARCH_GEL.get(), 1));
        register(AlchemyPillType.CLEANSING, 50, entry(ModItems.FROSTLOTUS_FLOWER.get(), 2), entry(ModItems.MOONSHADE_LEAF.get(), 1), entry(ModItems.HERB_ESSENCE.get(), 1), entry(ModItems.WHEAT_SPIRIT_POWDER.get(), 1), entry(ModItems.BRIGHT_EYE_EXTRACT.get(), 1));
        register(AlchemyPillType.SPIRIT_GATHERING, 120, entry(ModItems.MANADEW_FLOWER.get(), 2), entry(ModItems.JADEHEART_HERB.get(), 2), entry(ModItems.SPIRIT_ESSENCE.get(), 1));
        register(AlchemyPillType.MIND_FOCUS, 120, entry(ModItems.MOONSHADE_LEAF.get(), 3), entry(ModItems.FROSTLOTUS_FLOWER.get(), 1), entry(ModItems.SPIRIT_ESSENCE.get(), 2), entry(ModItems.BRIGHT_EYE_EXTRACT.get(), 1));
        register(AlchemyPillType.BODY_TEMPERING, 120, entry(ModItems.EARTHMARROW_ROOT.get(), 3), entry(ModItems.BLOODBUD_HERB.get(), 2), entry(ModItems.SPIRIT_ESSENCE.get(), 1));
        register(AlchemyPillType.GALE, 120, entry(ModItems.WINDBREATH_HERB.get(), 3), entry(ModItems.THUNDERVEIN_HERB.get(), 1), entry(ModItems.SPIRIT_ESSENCE.get(), 1));
        register(AlchemyPillType.FIRE_WARD, 150, entry(ModItems.EMBERCAP_FUNGUS.get(), 2), entry(ModItems.SUNFLARE_BLOSSOM.get(), 2), entry(ModItems.FLAME_ESSENCE.get(), 2), entry(ModItems.SPIRIT_ESSENCE.get(), 1));
        register(AlchemyPillType.WATER_WARD, 150, entry(ModItems.FROSTLOTUS_FLOWER.get(), 2), entry(ModItems.MOONSHADE_LEAF.get(), 2), entry(ModItems.FROST_ESSENCE.get(), 2), entry(ModItems.SPIRIT_ESSENCE.get(), 1));
        register(AlchemyPillType.BARRIER_BREAKING, 300, entry(ModItems.THUNDERVEIN_HERB.get(), 2), entry(ModItems.SUNFLARE_BLOSSOM.get(), 2), entry(ModItems.EARTHMARROW_ROOT.get(), 1), entry(ModItems.THUNDER_ESSENCE.get(), 2), entry(ModItems.SPIRIT_ESSENCE.get(), 2));
        register(AlchemyPillType.MERIDIAN_GUARD, 300, entry(ModItems.EARTHMARROW_ROOT.get(), 2), entry(ModItems.JADEHEART_HERB.get(), 2), entry(ModItems.SPIRITROOT_HERB.get(), 1), entry(ModItems.SPIRIT_ESSENCE.get(), 3), entry(ModItems.PILL_GUARD_JADE.get(), 1));
        register(AlchemyPillType.MYSTIC_ORIGIN, 300, entry(ModItems.JADEHEART_HERB.get(), 2), entry(ModItems.MOONSHADE_LEAF.get(), 2), entry(ModItems.MANADEW_FLOWER.get(), 2), entry(ModItems.SOULBLOOM_ORCHID.get(), 1), entry(ModItems.SPIRIT_ESSENCE.get(), 4));
        register(AlchemyPillType.NINE_TURN_REVIVAL, 600, entry(ModItems.BLOODBUD_HERB.get(), 6), entry(ModItems.SOULBLOOM_ORCHID.get(), 4), entry(ModItems.SUNFLARE_BLOSSOM.get(), 4), entry(ModItems.SPIRITROOT_HERB.get(), 4), entry(ModItems.THUNDERVEIN_HERB.get(), 3), entry(ModItems.SPIRIT_ESSENCE.get(), 4), entry(ModItems.PILL_GUARD_JADE.get(), 2));
    }

    private AlchemyRecipeRegistry() {
    }

    public static Optional<AlchemyRecipe> get(AlchemyPillType type) {
        return Optional.ofNullable(RECIPES.get(type));
    }

    public static List<AlchemyRecipe> all() {
        return List.copyOf(RECIPES.values());
    }

    public static ItemStack createOutput(AlchemyPillType type, int quality, int pattern) {
        ItemStack stack = new ItemStack(pillItem(type));
        RpgItemDataBridge.set(stack, ModDataComponents.ALCHEMY_QUALITY, quality);
        RpgItemDataBridge.set(stack, ModDataComponents.ALCHEMY_PATTERN, pattern);
        return stack;
    }

    public static ItemStack createFormula(AlchemyPillType type) {
        return new ItemStack(formulaItem(type));
    }

    private static Item pillItem(AlchemyPillType type) {
        return switch (type) {
            case REJUVENATION -> ModItems.REJUVENATION_PILL.get();
            case MANA_RETURN -> ModItems.MANA_RETURN_PILL.get();
            case VIGOR_RETURN -> ModItems.VIGOR_RETURN_PILL.get();
            case CLEANSING -> ModItems.CLEANSING_PILL.get();
            case SPIRIT_GATHERING -> ModItems.SPIRIT_GATHERING_PILL.get();
            case MIND_FOCUS -> ModItems.MIND_FOCUS_PILL.get();
            case BODY_TEMPERING -> ModItems.BODY_TEMPERING_PILL.get();
            case GALE -> ModItems.GALE_PILL.get();
            case FIRE_WARD -> ModItems.FIRE_WARD_PILL.get();
            case WATER_WARD -> ModItems.WATER_WARD_PILL.get();
            case BARRIER_BREAKING -> ModItems.BARRIER_BREAKING_PILL.get();
            case MERIDIAN_GUARD -> ModItems.MERIDIAN_GUARD_PILL.get();
            case MYSTIC_ORIGIN -> ModItems.MYSTIC_ORIGIN_PILL.get();
            case NINE_TURN_REVIVAL -> ModItems.NINE_TURN_REVIVAL_PILL.get();
        };
    }

    private static Item formulaItem(AlchemyPillType type) {
        return switch (type) {
            case REJUVENATION -> ModItems.REJUVENATION_PILL_FORMULA.get();
            case MANA_RETURN -> ModItems.MANA_RETURN_PILL_FORMULA.get();
            case VIGOR_RETURN -> ModItems.VIGOR_RETURN_PILL_FORMULA.get();
            case CLEANSING -> ModItems.CLEANSING_PILL_FORMULA.get();
            case SPIRIT_GATHERING -> ModItems.SPIRIT_GATHERING_PILL_FORMULA.get();
            case MIND_FOCUS -> ModItems.MIND_FOCUS_PILL_FORMULA.get();
            case BODY_TEMPERING -> ModItems.BODY_TEMPERING_PILL_FORMULA.get();
            case GALE -> ModItems.GALE_PILL_FORMULA.get();
            case FIRE_WARD -> ModItems.FIRE_WARD_PILL_FORMULA.get();
            case WATER_WARD -> ModItems.WATER_WARD_PILL_FORMULA.get();
            case BARRIER_BREAKING -> ModItems.BARRIER_BREAKING_PILL_FORMULA.get();
            case MERIDIAN_GUARD -> ModItems.MERIDIAN_GUARD_PILL_FORMULA.get();
            case MYSTIC_ORIGIN -> ModItems.MYSTIC_ORIGIN_PILL_FORMULA.get();
            case NINE_TURN_REVIVAL -> ModItems.NINE_TURN_REVIVAL_PILL_FORMULA.get();
        };
    }

    private static void register(AlchemyPillType type, int seconds, AlchemyRecipe.Entry... ingredients) {
        RECIPES.put(type, new AlchemyRecipe(type, seconds * 20, List.of(ingredients)));
    }

    private static AlchemyRecipe.Entry entry(Item item, int count) {
        return new AlchemyRecipe.Entry(item, count);
    }
}
