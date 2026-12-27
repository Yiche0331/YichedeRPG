package com.yichede.yichederrpg.alchemy;

import net.minecraft.world.item.Item;

import java.util.List;

public record AlchemyRecipe(
        AlchemyPillType type,
        int baseTicks,
        List<Entry> ingredients
) {
    public record Entry(Item item, int count) {
    }
}
