package com.yichede.yichederrpg.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

public final class RpgRegistryBridge {
    private RpgRegistryBridge() {
    }

    public static Identifier itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    public static Identifier blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    public static Identifier entityTypeId(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type);
    }

    public static Identifier recipeTypeId(RecipeType<?> type) {
        return BuiltInRegistries.RECIPE_TYPE.getKey(type);
    }

    public static Optional<Item> item(Identifier id) {
        return BuiltInRegistries.ITEM.getOptional(id);
    }

    public static Item itemOrAir(Identifier id) {
        return item(id).orElse(Items.AIR);
    }

    public static Optional<Block> block(Identifier id) {
        return BuiltInRegistries.BLOCK.getOptional(id);
    }

    public static Block blockOrAir(Identifier id) {
        return block(id).orElse(Blocks.AIR);
    }

    public static Optional<EntityType<?>> entityType(Identifier id) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id);
    }

    public static EntityType<?> entityTypeOrNull(Identifier id) {
        return entityType(id).orElse(null);
    }

    public static Set<Identifier> itemIds() {
        return BuiltInRegistries.ITEM.keySet();
    }

    public static Stream<EntityType<?>> entityTypes() {
        return BuiltInRegistries.ENTITY_TYPE.entrySet().stream()
                .map(Map.Entry::getValue);
    }
}
