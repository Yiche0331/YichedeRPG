package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.SpiritPoolBlockEntity;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritPoolCoreBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(
            box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D),
            box(3.0D, 2.0D, 3.0D, 13.0D, 4.0D, 13.0D)
    );

    public SpiritPoolCoreBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritPoolBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || ModDimensions.isRPGHubMirror(level) ? null
                : createTickerHelper(type, ModBlockEntities.SPIRIT_POOL.get(), SpiritPoolBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!ModDimensions.isRPGHubMirror(level) && level.getBlockEntity(pos) instanceof SpiritPoolBlockEntity pool) {
            player.openMenu(pool);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof SpiritPoolBlockEntity pool) {
            Containers.dropContents(level, pos, pool);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
