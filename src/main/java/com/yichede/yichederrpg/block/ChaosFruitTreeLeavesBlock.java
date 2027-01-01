package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosFruitTreeLeavesBlock extends LeavesBlock {

    public ChaosFruitTreeLeavesBlock(BlockBehaviour.Properties properties) {
        super(java.util.Optional.empty(), properties);
    }


    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return false;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextFloat() < 0.01F && level.isEmptyBlock(pos.below())) {
            ParticleUtils.spawnParticleBelow(level, pos, random, ModParticles.RPG_PETAL_MOTE.get());
        }
    }
}
