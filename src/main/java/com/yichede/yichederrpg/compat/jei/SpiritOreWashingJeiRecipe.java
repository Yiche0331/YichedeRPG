package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.machine.SpiritOreWashingRecipes;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public record SpiritOreWashingJeiRecipe(ItemStack input, List<ItemStack> outputs, int mode, int fluidCost, int ticks) {
    public static List<SpiritOreWashingJeiRecipe> createRecipes() {
        List<SpiritOreWashingJeiRecipe> recipes = new ArrayList<>();
        addOrdinary(recipes, Items.COAL_ORE, Items.COAL, 1);
        addOrdinary(recipes, Items.COPPER_ORE, Items.RAW_COPPER, 2);
        addOrdinary(recipes, Items.IRON_ORE, Items.RAW_IRON, 1);
        addOrdinary(recipes, Items.GOLD_ORE, Items.RAW_GOLD, 1);
        addOrdinary(recipes, Items.REDSTONE_ORE, Items.REDSTONE, 4);
        addOrdinary(recipes, Items.LAPIS_ORE, Items.LAPIS_LAZULI, 4);
        addOrdinary(recipes, Items.DIAMOND_ORE, Items.DIAMOND, 1);
        addOrdinary(recipes, Items.EMERALD_ORE, Items.EMERALD, 1);
        addOrdinary(recipes, Items.NETHER_QUARTZ_ORE, Items.QUARTZ, 1);
        addOrdinary(recipes, Items.NETHER_GOLD_ORE, Items.GOLD_NUGGET, 2);
        for (int mode = 0; mode <= 2; mode++) {
            recipes.add(new SpiritOreWashingJeiRecipe(new ItemStack(ModBlocks.SPIRIT_STONE_ORE.get()),
                    List.of(new ItemStack(ModItems.LOW_SPIRIT_STONE.get()), new ItemStack(ModItems.MID_SPIRIT_STONE.get()),
                            new ItemStack(ModItems.HIGH_SPIRIT_STONE.get()), new ItemStack(ModItems.PEAK_SPIRIT_STONE.get()),
                            new ItemStack(ModItems.HEAVENLY_SPIRIT_STONE.get()), new ItemStack(ModItems.STONE_DUST.get(), 2)),
                    mode, mode == 2 ? 1500 : 1000, mode == 2 ? 340 : 240));
        }
        recipes.add(new SpiritOreWashingJeiRecipe(new ItemStack(Items.ANCIENT_DEBRIS),
                List.of(new ItemStack(Items.NETHERITE_SCRAP, 2)), 1, 4000, 600));
        recipes.add(new SpiritOreWashingJeiRecipe(new ItemStack(Items.ANCIENT_DEBRIS),
                List.of(new ItemStack(Items.NETHERITE_SCRAP, 2), new ItemStack(Items.GOLD_NUGGET, 4)), 2, 6000, 900));
        return List.copyOf(recipes);
    }

    private static void addOrdinary(List<SpiritOreWashingJeiRecipe> recipes, net.minecraft.world.item.Item input,
                                    net.minecraft.world.item.Item output, int base) {
        recipes.add(recipe(input, output, base, 0, 1000, 200));
        recipes.add(recipe(input, output, base + 1, 1, 1000, 200));
        recipes.add(recipe(input, output, base + 2, 2, 1500, 300));
    }

    private static SpiritOreWashingJeiRecipe recipe(net.minecraft.world.item.Item input, net.minecraft.world.item.Item output,
                                                     int count, int mode, int cost, int ticks) {
        return new SpiritOreWashingJeiRecipe(new ItemStack(input),
                List.of(new ItemStack(output, count), new ItemStack(ModItems.STONE_DUST.get(), 2)), mode, cost, ticks);
    }

    public ItemStack fluidIcon() {
        return mode == SpiritOreWashingRecipes.MODE_WATER ? new ItemStack(Items.WATER_BUCKET) : new ItemStack(ModItems.LOW_SPIRIT_STONE.get());
    }
}
