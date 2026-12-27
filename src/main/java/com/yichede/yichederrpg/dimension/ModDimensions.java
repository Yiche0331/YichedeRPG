package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgPlatform;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;

import java.util.ArrayList;
import java.util.List;

public class ModDimensions {
    private static final int LEGACY_END_POOL_SIZE = 20;
    public static final int NEST_INSTANCE_POOL_SIZE = 32;
    
    // ==================== RPG 大廳 ====================
    public static final ResourceKey<Level> RPG_HUB_LEVEL = RpgPlatform.levelKey("rpg_hub");
    public static final ResourceKey<Level> RPG_HUB_MIRROR_LEVEL = RpgPlatform.levelKey("rpg_hub_mirror");
    
    public static final ResourceKey<DimensionType> RPG_HUB_TYPE = RpgPlatform.dimensionTypeKey("rpg_hub");
    public static final ResourceKey<DimensionType> RPG_HUB_MIRROR_TYPE = RpgPlatform.dimensionTypeKey("rpg_hub_mirror");
            
    public static boolean isRPGHub(Level level) {
        return level.dimension().equals(RPG_HUB_LEVEL);
    }

    public static boolean isRPGHubMirror(Level level) {
        return level.dimension().equals(RPG_HUB_MIRROR_LEVEL);
    }

    public static boolean isRPGHubLike(Level level) {
        return isRPGHub(level) || isRPGHubMirror(level);
    }
    
    public static boolean isRPGDimension(Level level) {
        return isRPGHubLike(level) || isNestSpace(level) || isDungeon(level);
    }

    // ==================== 副本維度類型 ====================
    public static final ResourceKey<Level> DUNGEON_PLAINS_LEVEL = RpgPlatform.levelKey("dungeon_plains");

    public static final ResourceKey<Level> DUNGEON_DESERT_LEVEL = RpgPlatform.levelKey("dungeon_desert");

    public static final ResourceKey<Level> DUNGEON_ICE_LEVEL = RpgPlatform.levelKey("dungeon_ice");

    public static final ResourceKey<Level> DUNGEON_NETHER_LEVEL = RpgPlatform.levelKey("dungeon_nether");

    public static final ResourceKey<Level> DUNGEON_END_LEVEL = RpgPlatform.levelKey("dungeon_end");

    public static final ResourceKey<Level> DUNGEON_END_OUTER_LEVEL = RpgPlatform.levelKey("dungeon_end_outer");

    public static final ResourceKey<Level> DUNGEON_RIFT_LEVEL = RpgPlatform.levelKey("dungeon_rift");

    public static final ResourceKey<Level> DUNGEON_HERB_REALM_LEVEL = RpgPlatform.levelKey("dungeon_herb_realm");

    public static final ResourceKey<Level> DUNGEON_ANCIENT_CAVE_LEVEL = RpgPlatform.levelKey("dungeon_ancient_cave");

    public static final ResourceKey<Level> WORLD_BOSS_ARENA_LEVEL = RpgPlatform.levelKey("world_boss_arena");

    public static final ResourceKey<Level> NEST_SPACE_LEVEL = RpgPlatform.levelKey("nest_space");

    public static final ResourceKey<DimensionType> DUNGEON_PLAINS_TYPE = RpgPlatform.dimensionTypeKey("dungeon_plains");
    
    public static final ResourceKey<DimensionType> DUNGEON_DESERT_TYPE = RpgPlatform.dimensionTypeKey("dungeon_desert");
            
    public static final ResourceKey<DimensionType> DUNGEON_ICE_TYPE = RpgPlatform.dimensionTypeKey("dungeon_ice");
            
    public static final ResourceKey<DimensionType> DUNGEON_NETHER_TYPE = RpgPlatform.dimensionTypeKey("dungeon_nether");
            
    public static final ResourceKey<DimensionType> DUNGEON_END_TYPE = RpgPlatform.dimensionTypeKey("dungeon_end");

    public static final ResourceKey<DimensionType> DUNGEON_END_OUTER_TYPE = RpgPlatform.dimensionTypeKey("dungeon_end_outer");
            
    public static final ResourceKey<DimensionType> DUNGEON_RIFT_TYPE = RpgPlatform.dimensionTypeKey("dungeon_rift");

    public static final ResourceKey<DimensionType> DUNGEON_HERB_REALM_TYPE = RpgPlatform.dimensionTypeKey("dungeon_herb_realm");

    public static final ResourceKey<DimensionType> NEST_SPACE_TYPE = RpgPlatform.dimensionTypeKey("nest_space");

    public static boolean isNestSpace(Level level) {
        return level.dimension().equals(NEST_SPACE_LEVEL) || isNestInstanceDimension(level.dimension());
    }

    public static boolean isDungeon(Level level) {
        return isDungeonDimension(level.dimension());
    }

    public static boolean isDungeonDimension(ResourceKey<Level> dimension) {
        return dimension.equals(DUNGEON_PLAINS_LEVEL)
                || dimension.equals(DUNGEON_DESERT_LEVEL)
                || dimension.equals(DUNGEON_ICE_LEVEL)
                || dimension.equals(DUNGEON_NETHER_LEVEL)
                || dimension.equals(DUNGEON_END_LEVEL)
                || dimension.equals(DUNGEON_END_OUTER_LEVEL)
                || dimension.equals(DUNGEON_RIFT_LEVEL)
                || dimension.equals(DUNGEON_HERB_REALM_LEVEL)
                || dimension.equals(DUNGEON_ANCIENT_CAVE_LEVEL)
                || isEndPoolDimension(dimension)
                || (dimension.identifier().getNamespace().equals(YiCheDeRPG.MOD_ID)
                && dimension.identifier().getPath().startsWith("instance_"));
    }

    /** Exact old save keys only, for the existing cleanup policy. Never allocate them for new sessions. */
    public static List<ResourceKey<Level>> legacyEndPoolLevels() {
        List<ResourceKey<Level>> levels = new ArrayList<>();
        for (int i = 1; i <= LEGACY_END_POOL_SIZE; i++) {
            levels.add(RpgPlatform.levelKey(String.format(java.util.Locale.ROOT, "dungeon_end_%02d", i)));
        }
        return levels;
    }

    public static ResourceKey<Level> nestInstanceLevel(int index) {
        return RpgPlatform.levelKey(String.format("nest_instance_%02d", index));
    }

    public static List<ResourceKey<Level>> nestInstanceLevels() {
        List<ResourceKey<Level>> levels = new ArrayList<>();
        for (int i = 1; i <= NEST_INSTANCE_POOL_SIZE; i++) {
            levels.add(nestInstanceLevel(i));
        }
        return levels;
    }

    public static boolean isNestInstanceDimension(ResourceKey<Level> dimension) {
        if (!dimension.identifier().getNamespace().equals(YiCheDeRPG.MOD_ID)) {
            return false;
        }
        String path = dimension.identifier().getPath();
        if (!path.startsWith("nest_instance_")) {
            return false;
        }
        if (path.length() != "nest_instance_".length() + 2) {
            return false;
        }
        try {
            int index = Integer.parseInt(path.substring("nest_instance_".length()));
            return index >= 1 && index <= NEST_INSTANCE_POOL_SIZE;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean isEndPoolDimension(ResourceKey<Level> dimension) {
        if (!dimension.identifier().getNamespace().equals(YiCheDeRPG.MOD_ID)) {
            return false;
        }
        String path = dimension.identifier().getPath();
        if (!path.startsWith("dungeon_end_")) {
            return false;
        }
        try {
            int index = Integer.parseInt(path.substring("dungeon_end_".length()));
            return index >= 1 && index <= LEGACY_END_POOL_SIZE;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
