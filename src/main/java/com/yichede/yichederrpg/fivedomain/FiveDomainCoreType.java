package com.yichede.yichederrpg.fivedomain;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonManager;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Locale;

public enum FiveDomainCoreType {
    PLAINS("plains", "草原核心"),
    SNOW("snow", "雪地核心"),
    DESERT("desert", "沙漠核心"),
    NETHER("nether", "地獄核心"),
    END("end", "終界核心");

    private final String id;
    private final String displayName;

    FiveDomainCoreType(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public Item item() {
        return switch (this) {
            case PLAINS -> ModItems.PLAINS_CORE.get();
            case SNOW -> ModItems.SNOW_CORE.get();
            case DESERT -> ModItems.DESERT_CORE.get();
            case NETHER -> ModItems.NETHER_CORE.get();
            case END -> ModItems.END_CORE.get();
        };
    }

    public ItemStack stack() {
        return new ItemStack(item());
    }

    @Nullable
    public static FiveDomainCoreType byId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        for (FiveDomainCoreType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }

    @Nullable
    public static FiveDomainCoreType fromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (FiveDomainCoreType type : values()) {
            if (stack.is(type.item())) {
                return type;
            }
        }
        return null;
    }

    @Nullable
    public static FiveDomainCoreType forMobLocation(Mob mob) {
        Level level = mob.level();
        if (level.dimension().equals(Level.NETHER)) {
            return NETHER;
        }
        if (level.dimension().equals(Level.END)) {
            return END;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }

        FiveDomainCoreType dungeonCore = forDungeon(serverLevel, mob);
        if (dungeonCore != null) {
            return dungeonCore;
        }

        if (!level.dimension().equals(Level.OVERWORLD)) {
            return null;
        }

        Identifier biomeId = serverLevel.registryAccess()
                .lookupOrThrow(Registries.BIOME)
                .getKey(serverLevel.getBiome(mob.blockPosition()).value());
        if (biomeId == null) {
            return null;
        }
        String path = biomeId.getPath().toLowerCase(Locale.ROOT);
        if (path.contains("snow") || path.contains("frozen") || path.contains("ice")
                || path.equals("grove") || path.equals("jagged_peaks") || path.equals("frozen_peaks")) {
            return SNOW;
        }
        if (path.contains("desert") || path.contains("badlands")) {
            return DESERT;
        }
        if (path.contains("plains") || path.contains("meadow") || path.contains("savanna")) {
            return PLAINS;
        }
        return null;
    }

    @Nullable
    private static FiveDomainCoreType forDungeon(ServerLevel level, Mob mob) {
        if (level.dimension().equals(ModDimensions.DUNGEON_PLAINS_LEVEL)) {
            return PLAINS;
        }
        if (level.dimension().equals(ModDimensions.DUNGEON_DESERT_LEVEL)) {
            return DESERT;
        }
        if (level.dimension().equals(ModDimensions.DUNGEON_ICE_LEVEL)) {
            return SNOW;
        }
        if (level.dimension().equals(ModDimensions.DUNGEON_NETHER_LEVEL)) {
            return NETHER;
        }
        if (level.dimension().equals(ModDimensions.DUNGEON_END_LEVEL)
                || level.dimension().equals(ModDimensions.DUNGEON_END_OUTER_LEVEL)
                || ModDimensions.isEndPoolDimension(level.dimension())) {
            return END;
        }
        if (level.dimension().equals(ModDimensions.DUNGEON_RIFT_LEVEL)) {
            return randomCore(mob);
        }
        if (level.dimension().equals(ModDimensions.DUNGEON_HERB_REALM_LEVEL)) {
            return PLAINS;
        }
        if (!ModDimensions.isDungeon(level)) {
            return null;
        }
        return DungeonManager.findInstanceAt(level, mob.blockPosition())
                .map(info -> forDungeonTypeId(info.typeId(), mob))
                .orElse(null);
    }

    @Nullable
    private static FiveDomainCoreType forDungeonTypeId(String typeId, Mob mob) {
        return switch (typeId) {
            case "plains" -> PLAINS;
            case "desert" -> DESERT;
            case "ice" -> SNOW;
            case "nether" -> NETHER;
            case "end", "end_outer" -> END;
            case "rift" -> randomCore(mob);
            case "herb_realm" -> PLAINS;
            default -> null;
        };
    }

    private static FiveDomainCoreType randomCore(Mob mob) {
        FiveDomainCoreType[] values = values();
        return values[mob.getRandom().nextInt(values.length)];
    }
}
