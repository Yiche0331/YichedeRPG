package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.SpiritForgingAnvilBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritForgingAnvilBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(
            box(1.0D, 0.0D, 2.0D, 15.0D, 3.0D, 14.0D),
            box(5.0D, 3.0D, 5.0D, 11.0D, 8.0D, 11.0D),
            box(2.0D, 8.0D, 3.0D, 14.0D, 12.0D, 13.0D),
            box(0.0D, 9.0D, 5.0D, 2.0D, 11.0D, 11.0D),
            box(14.0D, 9.0D, 5.0D, 16.0D, 11.0D, 11.0D)
    );

    public SpiritForgingAnvilBlock(BlockBehaviour.Properties properties) {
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
        return new SpiritForgingAnvilBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof SpiritForgingAnvilBlockEntity anvil) {
            player.openMenu(anvil);
            player.awardStat(Stats.INTERACT_WITH_ANVIL);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof SpiritForgingAnvilBlockEntity anvil) {
            Containers.dropContents(level, pos, anvil);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
