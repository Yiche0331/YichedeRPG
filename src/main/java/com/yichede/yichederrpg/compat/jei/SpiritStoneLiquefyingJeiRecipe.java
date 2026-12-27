package com.yichede.yichederrpg.compat.jei;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record SpiritStoneLiquefyingJeiRecipe(ItemStack input, int liquid) {
    public static List<SpiritStoneLiquefyingJeiRecipe> createRecipes() {
        return List.of(ModItems.LOW_SPIRIT_STONE, ModItems.MID_SPIRIT_STONE, ModItems.HIGH_SPIRIT_STONE,
                        ModItems.PEAK_SPIRIT_STONE, ModItems.HEAVENLY_SPIRIT_STONE).stream()
                .map(item -> new ItemStack(item.get()))
                .map(stack -> new SpiritStoneLiquefyingJeiRecipe(stack, SpiritStoneItem.liquidValue(stack)))
                .toList();
    }
}
