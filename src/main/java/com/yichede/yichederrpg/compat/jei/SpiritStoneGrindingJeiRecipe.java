package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public record SpiritStoneGrindingJeiRecipe(
        ItemStack input,
        ItemStack spiritPowder,
        ItemStack stoneDust,
        ItemStack highPurityPowder,
        int ticks,
        double highPurityChance
) {
    public static List<SpiritStoneGrindingJeiRecipe> createRecipes() {
        return List.of(
                recipe(new ItemStack(ModItems.LOW_SPIRIT_STONE.get()), 2, 4, 0, 200, 0.0D),
                recipe(new ItemStack(ModItems.MID_SPIRIT_STONE.get()), 4, 3, 0, 320, 0.0D),
                recipe(new ItemStack(ModItems.HIGH_SPIRIT_STONE.get()), 8, 2, 1, 520, 0.05D),
                recipe(new ItemStack(ModItems.PEAK_SPIRIT_STONE.get()), 14, 1, 1, 840, 0.20D),
                recipe(new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get()), 0, 0, 8, 1400, 0.0D),
                mineral(new ItemStack(Items.SULFUR), new ItemStack(ModItems.SULFUR_POWDER.get(), 4), 160),
                mineral(new ItemStack(Items.SULFUR_SPIKE), new ItemStack(ModItems.SULFUR_POWDER.get()), 60),
                mineral(new ItemStack(Items.CINNABAR), new ItemStack(ModItems.CINNABAR_POWDER.get(), 4), 160)
        );
    }

    public static List<ItemStack> fuelStacks() {
        return HerbEssenceExtractionJeiRecipe.fuelStacks();
    }

    private static SpiritStoneGrindingJeiRecipe recipe(ItemStack input, int powder, int dust, int pure,
                                                        int ticks, double chance) {
        return new SpiritStoneGrindingJeiRecipe(
                input,
                stack(ModItems.SPIRIT_STONE_POWDER.get(), powder),
                stack(ModItems.STONE_DUST.get(), dust),
                stack(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get(), pure),
                ticks,
                chance
        );
    }

    private static SpiritStoneGrindingJeiRecipe mineral(ItemStack input, ItemStack output, int ticks) {
        return new SpiritStoneGrindingJeiRecipe(input, output, ItemStack.EMPTY, ItemStack.EMPTY, ticks, 0.0D);
    }

    private static ItemStack stack(net.minecraft.world.item.Item item, int count) {
        return count <= 0 ? ItemStack.EMPTY : new ItemStack(item, count);
    }
}
