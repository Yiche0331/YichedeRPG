package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

public record HerbEssenceExtractionJeiRecipe(List<ItemStack> inputs, int inputCount, ItemStack output, int ticks) {
    private static final int EXTRACT_TICKS = 100;

    public static List<HerbEssenceExtractionJeiRecipe> createRecipes() {
        return List.of(
                single(Items.WHEAT, 4, ModItems.WHEAT_SPIRIT_POWDER),
                single(Items.POTATO, 4, ModItems.POTATO_STARCH_GEL),
                single(Items.CARROT, 12, ModItems.BRIGHT_EYE_EXTRACT),
                new HerbEssenceExtractionJeiRecipe(herbInputs(16), 16, new ItemStack(ModItems.HERB_ESSENCE.get()), EXTRACT_TICKS)
        );
    }

    public static List<ItemStack> fuelStacks() {
        return List.of(
                new ItemStack(ModItems.LOW_SPIRIT_STONE.get()),
                new ItemStack(ModItems.MID_SPIRIT_STONE.get()),
                new ItemStack(ModItems.HIGH_SPIRIT_STONE.get()),
                new ItemStack(ModItems.PEAK_SPIRIT_STONE.get()),
                new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get())
        );
    }

    private static HerbEssenceExtractionJeiRecipe single(Item input, int count, Supplier<? extends Item> output) {
        return new HerbEssenceExtractionJeiRecipe(
                List.of(new ItemStack(input, count)),
                count,
                new ItemStack(output.get()),
                EXTRACT_TICKS
        );
    }

    private static List<ItemStack> herbInputs(int count) {
        return List.of(
                new ItemStack(ModItems.BLOODBUD_HERB.get(), count),
                new ItemStack(ModItems.MANADEW_FLOWER.get(), count),
                new ItemStack(ModItems.WINDBREATH_HERB.get(), count),
                new ItemStack(ModItems.SPIRITROOT_HERB.get(), count),
                new ItemStack(ModItems.EMBERCAP_FUNGUS.get(), count),
                new ItemStack(ModItems.FROSTLOTUS_FLOWER.get(), count),
                new ItemStack(ModItems.THUNDERVEIN_HERB.get(), count),
                new ItemStack(ModItems.MOONSHADE_LEAF.get(), count),
                new ItemStack(ModItems.SUNFLARE_BLOSSOM.get(), count),
                new ItemStack(ModItems.EARTHMARROW_ROOT.get(), count),
                new ItemStack(ModItems.JADEHEART_HERB.get(), count),
                new ItemStack(ModItems.SOULBLOOM_ORCHID.get(), count)
        );
    }
}
