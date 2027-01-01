package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.particles.ParticleTypes;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritPoolLiquidBlock extends SpiritPoolFrameBlock {
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 7);
    private static final VoxelShape[] SHAPES = new VoxelShape[8];

    static {
        for (int level = 0; level < SHAPES.length; level++) {
            SHAPES[level] = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D + level * 2.0D, 16.0D);
        }
    }

    public SpiritPoolLiquidBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LEVEL)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (ModDimensions.isRPGHubMirror(level) || random.nextInt(8) != 0) {
            return;
        }
        double y = pos.getY() + (2.0D + state.getValue(LEVEL) * 2.0D) / 16.0D;
        level.addParticle(ParticleTypes.END_ROD,
                pos.getX() + random.nextDouble(), y + 0.04D, pos.getZ() + random.nextDouble(),
                0.0D, 0.01D, 0.0D);
    }
}
