package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.SpiritFluidPipeBlockEntity;
import com.yichede.yichederrpg.machine.PipeNetworkAPI;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritFluidPipeBlock extends BaseEntityBlock {
    public static final BooleanProperty DOWN = BooleanProperty.create("down");
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    private static final VoxelShape CORE = box(5, 5, 5, 11, 11, 11);
    private static final VoxelShape[] ARMS = {
            box(5, 0, 5, 11, 5, 11), box(5, 11, 5, 11, 16, 11),
            box(5, 5, 0, 11, 11, 5), box(5, 5, 11, 11, 11, 16),
            box(0, 5, 5, 5, 11, 11), box(11, 5, 5, 16, 11, 11)
    };

    public SpiritFluidPipeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(DOWN, false).setValue(UP, false)
                .setValue(NORTH, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(EAST, false));
    }

    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SpiritFluidPipeBlockEntity(pos, state); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(DOWN, UP, NORTH, SOUTH, WEST, EAST);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return updateConnections(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SPIRIT_FLUID_PIPE.get(),
                SpiritFluidPipeBlockEntity::serverTick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        for (Direction direction : Direction.values()) {
            if (state.getValue(property(direction))) shape = Shapes.or(shape, ARMS[direction.ordinal()]);
        }
        return shape;
    }

    private static BooleanProperty property(Direction direction) {
        return switch (direction) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    private static BlockState updateConnections(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            state = state.setValue(property(direction), connects(level, pos, direction));
        }
        return state;
    }

    private static boolean connects(BlockGetter level, BlockPos pos, Direction direction) {
        BlockPos neighbor = pos.relative(direction);
        if (level.getBlockEntity(neighbor) instanceof SpiritFluidPipeBlockEntity) return true;
        return level instanceof Level actualLevel
                && actualLevel.getCapability(Capabilities.Fluid.BLOCK, neighbor, direction.getOpposite()) != null;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel serverLevel) PipeNetworkAPI.current().ifPresent(pipes -> pipes.invalidate(serverLevel, pos));
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        PipeNetworkAPI.current().ifPresent(pipes -> pipes.invalidate(level, pos));
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, net.minecraft.world.level.block.Block neighborBlock,
                                   net.minecraft.world.level.redstone.Orientation orientation, boolean movedByPiston) {
        BlockState updated = updateConnections(state, level, pos);
        if (updated != state) level.setBlock(pos, updated, 3);
        if (level instanceof ServerLevel serverLevel) PipeNetworkAPI.current().ifPresent(pipes -> pipes.invalidate(serverLevel, pos));
        super.neighborChanged(state, level, pos, neighborBlock, orientation, movedByPiston);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof SpiritFluidPipeBlockEntity pipe
                && pipe.flowColor() != 0 && random.nextInt(6) == 0) {
            level.addParticle(random.nextBoolean() ? ParticleTypes.SPLASH : ParticleTypes.END_ROD,
                    pos.getX() + 0.35D + random.nextDouble() * 0.3D,
                    pos.getY() + 0.35D + random.nextDouble() * 0.3D,
                    pos.getZ() + 0.35D + random.nextDouble() * 0.3D, 0.0D, 0.005D, 0.0D);
        }
    }
}
