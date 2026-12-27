package com.yichede.yichederrpg.worldgen;

import com.mojang.serialization.MapCodec;
import com.yichede.yichederrpg.chaos.ChaosFruitTreeGenerator;
import com.yichede.yichederrpg.block.DormantChaosFruitTreeCoreBlock;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

public record ChaosFruitTreeFeature() implements Feature {
    public static final MapCodec<ChaosFruitTreeFeature> CODEC = MapCodec.unit(ChaosFruitTreeFeature::new);

    @Override
    public MapCodec<ChaosFruitTreeFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos base) {
        if (!Level.OVERWORLD.equals(level.getLevel().dimension())) {
            return false;
        }

        if (!level.isEmptyBlock(base) || !canSupportChaosTree(level.getBlockState(base.below()))) {
            return false;
        }
        if (!ChaosFruitTreeGenerator.canGrow(level, base)) {
            return false;
        }

        ChaosFruitTreeGenerator.grow(level, base, random);
        level.setBlock(base, ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get().defaultBlockState()
                .setValue(DormantChaosFruitTreeCoreBlock.AWAKENED, true)
                .setValue(DormantChaosFruitTreeCoreBlock.VITAL, false)
                .setValue(DormantChaosFruitTreeCoreBlock.GROWN, true)
                .setValue(DormantChaosFruitTreeCoreBlock.WILD, true), 3);
        ChaosFruitTreeGenerator.spawnFruits(level, base, random, 2 + random.nextInt(3));
        return true;
    }

    private static boolean canSupportChaosTree(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.FARMLAND);
    }
}
