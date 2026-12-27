package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class HerbCropBlock extends CropBlock {

    public HerbCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected ItemLike getBaseSeedId() {
        return this.asItem();
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.is(ModBlocks.SPIRIT_FARMLAND.get());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() != this || isMaxAge(current) || !level.getBlockState(pos.below()).is(ModBlocks.SPIRIT_FARMLAND.get())) {
            return;
        }
        if (random.nextInt(3) == 0) {
            level.setBlock(pos, getStateForAge(Math.min(getMaxAge(), getAge(current) + 1)), 2);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!isMaxAge(state) || random.nextInt(12) != 0) {
            return;
        }
        double x = pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.36D;
        double y = pos.getY() + 0.35D + random.nextDouble() * 0.58D;
        double z = pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.36D;
        level.addParticle(ParticleTypes.GLOW, x, y, z, 0.0D, 0.008D, 0.0D);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(this.asItem());
    }
}
