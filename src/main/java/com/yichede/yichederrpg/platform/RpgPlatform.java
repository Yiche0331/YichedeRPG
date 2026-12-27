package com.yichede.yichederrpg.platform;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

public final class RpgPlatform {
    private RpgPlatform() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, path);
    }

    public static Identifier parseId(String id) {
        return Identifier.parse(id);
    }

    public static Identifier tryParseId(String id) {
        return Identifier.tryParse(id);
    }

    public static ResourceKey<Level> levelKey(String path) {
        return levelKey(id(path));
    }

    public static ResourceKey<Level> levelKey(Identifier id) {
        return ResourceKey.create(Registries.DIMENSION, id);
    }

    public static ResourceKey<Level> levelKeyFromId(String id) {
        return levelKey(parseId(id));
    }

    public static ResourceKey<DimensionType> dimensionTypeKey(String path) {
        return ResourceKey.create(Registries.DIMENSION_TYPE, id(path));
    }
}
