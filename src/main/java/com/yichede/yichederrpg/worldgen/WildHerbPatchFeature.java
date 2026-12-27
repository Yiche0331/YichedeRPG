package com.yichede.yichederrpg.worldgen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

public record WildHerbPatchFeature(Holder<BlockStateProvider> toPlace) implements Feature {
    public static final MapCodec<WildHerbPatchFeature> CODEC = BlockStateProvider.CODEC.fieldOf("to_place")
            .xmap(WildHerbPatchFeature::new, WildHerbPatchFeature::toPlace);

    @Override
    public MapCodec<WildHerbPatchFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos) {
        if (!level.isEmptyBlock(pos)) {
            return false;
        }

        BlockPos soilPos = pos.below();
        BlockState originalSoil = level.getBlockState(soilPos);
        if (!canBecomeWildHerbSoil(originalSoil)) {
            return false;
        }

        BlockState cropState = toPlace.value().getOptionalState(level, random, pos);
        if (cropState == null) {
            return false;
        }
        if (cropState.getBlock() instanceof CropBlock crop) {
            cropState = crop.getStateForAge(crop.getMaxAge());
        }

        level.setBlock(soilPos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 2);
        if (!cropState.canSurvive(level, pos)) {
            level.setBlock(soilPos, originalSoil, 2);
            return false;
        }

        level.setBlock(pos, cropState, 2);
        return true;
    }

    private static boolean canBecomeWildHerbSoil(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.FARMLAND);
    }
}
