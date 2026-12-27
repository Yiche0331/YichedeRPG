package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.FiveDomainAltarBlockEntity;
import com.yichede.yichederrpg.fivedomain.FiveDomainCoreType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
public class FiveDomainAltarBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(
            box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D),
            box(2.0D, 3.0D, 2.0D, 14.0D, 6.0D, 14.0D),
            box(4.0D, 6.0D, 4.0D, 12.0D, 9.0D, 12.0D),
            box(6.0D, 9.0D, 6.0D, 10.0D, 14.0D, 10.0D)
    );

    public FiveDomainAltarBlock(BlockBehaviour.Properties properties) {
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
        return new FiveDomainAltarBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (FiveDomainCoreType.fromStack(stack) == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof FiveDomainAltarBlockEntity altar) {
            altar.handleCoreUse(player, stack);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof FiveDomainAltarBlockEntity altar) {
            altar.handleEmptyUse(player);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.05D;
        double cz = pos.getZ() + 0.5D;
        for (int i = 0; i < 2; i++) {
            double angle = (level.getGameTime() * 0.08D) + random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.42D + random.nextDouble() * 0.28D;
            level.addParticle(ParticleTypes.END_ROD,
                    cx + Math.cos(angle) * radius,
                    cy + random.nextDouble() * 0.65D,
                    cz + Math.sin(angle) * radius,
                    0.0D, 0.015D, 0.0D);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof FiveDomainAltarBlockEntity altar) {
            for (ItemStack stack : altar.storedCoreStacks()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
