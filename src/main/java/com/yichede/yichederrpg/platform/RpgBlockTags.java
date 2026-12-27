package com.yichede.yichederrpg.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Preserve the c: tags populated by NeoForge and third-party ores alongside vanilla 26.4.1. */
public final class RpgBlockTags {
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    public static final TagKey<Block> CLUSTERS = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "clusters"));

    private RpgBlockTags() {}

    public static boolean isOre(BlockState state) {
        return state.is(BlockTags.ORES) || state.is(ORES);
    }
}
