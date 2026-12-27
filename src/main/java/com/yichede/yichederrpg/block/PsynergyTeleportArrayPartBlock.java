package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.teleport.PsynergyTeleportManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

@SuppressWarnings({"null", "MissingNullability"})
public class PsynergyTeleportArrayPartBlock extends Block {
    public static final IntegerProperty OFFSET_X = IntegerProperty.create("offset_x", 0, 2);
    public static final IntegerProperty OFFSET_Y = IntegerProperty.create("offset_y", 0, 2);
    public static final IntegerProperty OFFSET_Z = IntegerProperty.create("offset_z", 0, 2);
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");
    private static final VoxelShape BASE_SHAPE = box(0.0D, 0.0D, 0.0D, 16.0D, 4.0D, 16.0D);
    private static final VoxelShape CORE_LOWER_SHAPE = box(3.0D, 0.0D, 3.0D, 13.0D, 16.0D, 13.0D);
    private static final VoxelShape CORE_UPPER_SHAPE = box(5.0D, 0.0D, 5.0D, 11.0D, 14.0D, 11.0D);

    public PsynergyTeleportArrayPartBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(OFFSET_X, 1)
                .setValue(OFFSET_Y, 0)
                .setValue(OFFSET_Z, 1)
                .setValue(BROKEN, false));
    }


    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(OFFSET_Y) == 0 ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeForState(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeForState(state);
    }

    private static VoxelShape shapeForState(BlockState state) {
        int offsetY = state.getValue(OFFSET_Y);
        if (offsetY == 0) {
            return BASE_SHAPE;
        }
        boolean centerColumn = state.getValue(OFFSET_X) == 1 && state.getValue(OFFSET_Z) == 1;
        if (!centerColumn) {
            return Shapes.empty();
        }
        return offsetY == 1 ? CORE_LOWER_SHAPE : CORE_UPPER_SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos mainPos = mainPos(pos, state);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            PsynergyTeleportManager.open(serverPlayer, mainPos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            BlockPos mainPos = mainPos(pos, state);
            BlockState mainState = level.getBlockState(mainPos);
            if (PsynergyTeleportArrayBlock.isArrayBlock(mainState)) {
                BlockEntity blockEntity = level.getBlockEntity(mainPos);
                if (!player.preventsBlockDrops() && mainState.canHarvestBlock(level, mainPos, player)) {
                    Block.dropResources(mainState, serverLevel, mainPos, blockEntity, player, player.getMainHandItem());
                }
                PsynergyTeleportManager.removeArrayStructure(serverLevel, mainPos, false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (!PsynergyTeleportManager.isStructureSwapInProgress()) {
            BlockPos mainPos = mainPos(pos, state);
            PsynergyTeleportManager.removeArrayStructure(level, mainPos, false);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    public static BlockPos mainPos(BlockPos pos, BlockState state) {
        int dx = state.getValue(OFFSET_X) - 1;
        int dy = state.getValue(OFFSET_Y);
        int dz = state.getValue(OFFSET_Z) - 1;
        return pos.offset(-dx, -dy, -dz);
    }

    public static BlockState stateForOffset(BlockState state, int dx, int dy, int dz, boolean broken) {
        return state.setValue(OFFSET_X, dx + 1)
                .setValue(OFFSET_Y, dy)
                .setValue(OFFSET_Z, dz + 1)
                .setValue(BROKEN, broken);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OFFSET_X, OFFSET_Y, OFFSET_Z, BROKEN);
    }
}
