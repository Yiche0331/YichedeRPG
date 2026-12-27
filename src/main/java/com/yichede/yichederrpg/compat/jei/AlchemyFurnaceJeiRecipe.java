package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.alchemy.AlchemyFurnaceTier;
import com.yichede.yichederrpg.alchemy.AlchemyQuality;
import com.yichede.yichederrpg.alchemy.AlchemyRecipe;
import com.yichede.yichederrpg.alchemy.AlchemyRecipeRegistry;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record AlchemyFurnaceJeiRecipe(
        AlchemyRecipe recipe,
        ItemStack formula,
        ItemStack output,
        AlchemyFurnaceTier minimumFurnaceTier
) {
    public static List<AlchemyFurnaceJeiRecipe> createRecipes() {
        return AlchemyRecipeRegistry.all().stream()
                .map(recipe -> new AlchemyFurnaceJeiRecipe(
                        recipe,
                        AlchemyRecipeRegistry.createFormula(recipe.type()),
                        AlchemyRecipeRegistry.createOutput(recipe.type(), AlchemyQuality.MORTAL, 0),
                        minimumFurnaceTier(recipe)
                ))
                .toList();
    }

    public List<ItemStack> ingredientStacks() {
        return recipe.ingredients().stream()
                .map(entry -> new ItemStack(entry.item(), entry.count()))
                .toList();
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

    public static List<ItemStack> optionalMaterialStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(new ItemStack(ModItems.STABILIZING_POWDER.get()));
        stacks.add(new ItemStack(ModItems.PILL_GUARD_JADE.get()));
        stacks.add(new ItemStack(ModItems.SPIRIT_ESSENCE.get()));
        stacks.add(new ItemStack(ModItems.MUTATED_HERB_ESSENCE.get()));
        stacks.add(new ItemStack(ModItems.FLAME_ESSENCE.get()));
        stacks.add(new ItemStack(ModItems.FROST_ESSENCE.get()));
        stacks.add(new ItemStack(ModItems.THUNDER_ESSENCE.get()));
        stacks.add(new ItemStack(ModItems.UNSTABLE_CHAOS_ESSENCE.get()));
        return stacks;
    }

    public static List<ItemStack> furnaceStacks() {
        return List.of(
                new ItemStack(ModItems.ROUGH_ALCHEMY_FURNACE.get()),
                new ItemStack(ModItems.BRONZE_ALCHEMY_FURNACE.get()),
                new ItemStack(ModItems.BLACK_IRON_ALCHEMY_FURNACE.get()),
                new ItemStack(ModItems.SPIRIT_ALCHEMY_FURNACE.get()),
                new ItemStack(ModItems.HEAVENLY_ALCHEMY_FURNACE.get()),
                new ItemStack(ModItems.CHAOS_ALCHEMY_FURNACE.get())
        );
    }

    private static AlchemyFurnaceTier minimumFurnaceTier(AlchemyRecipe recipe) {
        for (AlchemyFurnaceTier tier : AlchemyFurnaceTier.values()) {
            if (tier.supports(recipe.type())) {
                return tier;
            }
        }
        return AlchemyFurnaceTier.CHAOS;
    }
}
