package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class SpiritFarmlandBlock extends FarmlandBlock {

    public SpiritFarmlandBlock(BlockBehaviour.Properties properties) {
        super(net.minecraft.world.level.block.Blocks.DIRT, properties);
        registerDefaultState(stateDefinition.any().setValue(MOISTURE, MAX_MOISTURE));
    }


    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(MOISTURE) < MAX_MOISTURE) {
            level.setBlock(pos, state.setValue(MOISTURE, MAX_MOISTURE), 2);
        }
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        RpgDamageBridge.causeFallDamage(entity, (float) fallDistance, 1.0F, RpgDamageBridge.fall(level));
    }
}
