package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritGuidingStakeBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(
            box(4.0D, 0.0D, 4.0D, 12.0D, 2.0D, 12.0D),
            box(6.0D, 0.0D, 6.0D, 10.0D, 16.0D, 10.0D),
            box(5.0D, 5.0D, 5.0D, 11.0D, 7.0D, 11.0D),
            box(5.0D, 11.0D, 5.0D, 11.0D, 13.0D, 11.0D)
    );

    public SpiritGuidingStakeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        return belowState.isFaceSturdy(level, below, Direction.UP)
                || belowState.is(ModBlocks.SPIRIT_GUIDING_ARRAY.get())
                || belowState.is(ModBlocks.SPIRIT_GUIDING_RELAY.get())
                || belowState.is(ModBlocks.SPIRIT_GUIDING_STAKE.get());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) {
            return;
        }
        double y = pos.getY() + 0.25D + random.nextDouble() * 0.65D;
        level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5D, y, pos.getZ() + 0.5D,
                0.0D, 0.018D, 0.0D);
    }
}
