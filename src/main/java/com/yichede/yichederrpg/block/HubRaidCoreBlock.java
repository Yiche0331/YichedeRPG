package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.HubRaidCoreBlockEntity;
import com.yichede.yichederrpg.hubraid.HubServiceUnsealManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class HubRaidCoreBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = box(3.0D, 4.0D, 3.0D, 13.0D, 29.0D, 13.0D);

    public HubRaidCoreBlock(BlockBehaviour.Properties properties) {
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
        return new HubRaidCoreBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        return openUnsealScreen(level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return openUnsealScreen(level, pos, player);
    }

    private InteractionResult openUnsealScreen(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) {
            return pos.equals(HubServiceUnsealManager.corePos()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !HubServiceUnsealManager.isUnsealCore(serverLevel, pos)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            HubServiceUnsealManager.openScreen(serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 1.2D;
        double z = pos.getZ() + 0.5D;

        level.addParticle(ParticleTypes.END_ROD, x, y + 0.85D, z, 0.0D, 0.035D, 0.0D);
        if (random.nextInt(2) == 0) {
            level.addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    x + (random.nextDouble() - 0.5D) * 1.05D,
                    y - 0.45D + random.nextDouble() * 1.55D,
                    z + (random.nextDouble() - 0.5D) * 1.05D,
                    0.0D,
                    0.018D,
                    0.0D
            );
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(
                    ParticleTypes.REVERSE_PORTAL,
                    x + (random.nextDouble() - 0.5D) * 0.9D,
                    y - 0.35D + random.nextDouble() * 1.45D,
                    z + (random.nextDouble() - 0.5D) * 0.9D,
                    0.0D,
                    0.012D,
                    0.0D
            );
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(
                    ParticleTypes.GLOW,
                    x + (random.nextDouble() - 0.5D) * 1.25D,
                    y - 0.55D + random.nextDouble() * 1.7D,
                    z + (random.nextDouble() - 0.5D) * 1.25D,
                    0.0D,
                    0.012D,
                    0.0D
            );
        }
    }
}
