package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.PsynergyTurretBlockEntity;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.entity.player.Player;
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
public class PsynergyTurretBlock extends BaseEntityBlock {
    private static final DustParticleOptions TURRET_DUST = new DustParticleOptions(0x41E8FF, 1.25F);
    private static final DustParticleOptions TURRET_CORE_DUST = new DustParticleOptions(0xB8FFFF, 0.85F);
    private static final VoxelShape SHAPE = Shapes.or(
            box(2.0D, 0.0D, 2.0D, 14.0D, 2.0D, 14.0D),
            box(4.0D, 2.0D, 4.0D, 12.0D, 6.0D, 12.0D),
            box(1.0D, 7.0D, 6.0D, 15.0D, 9.0D, 10.0D),
            box(6.0D, 7.0D, 1.0D, 10.0D, 9.0D, 15.0D),
            box(5.0D, 6.0D, 5.0D, 11.0D, 15.0D, 11.0D)
    );

    public PsynergyTurretBlock(BlockBehaviour.Properties properties) {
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
        return new PsynergyTurretBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof PsynergyTurretBlockEntity turret) {
            player.openMenu(turret);
            player.awardStat(Stats.INTERACT_WITH_BEACON);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        super.onPlace(state, level, pos, previous, moved);
        if (level instanceof ServerLevel server) HubRaidManager.checkDefenseAfterEvent(server, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        HubRaidManager.checkDefenseAfterEvent(level, pos);
        if (level.getBlockEntity(pos) instanceof PsynergyTurretBlockEntity turret) {
            Containers.dropContents(level, pos, turret);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) {
            return;
        }
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.88D;
        double z = pos.getZ() + 0.5D;
        level.addParticle(TURRET_DUST, x, y, z,
                0.0D, 0.02D, 0.0D);
        if (random.nextBoolean()) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.36D + random.nextDouble() * 0.16D;
            level.addParticle(TURRET_CORE_DUST,
                    x + Math.cos(angle) * radius,
                    y + 0.1D + random.nextDouble() * 0.28D,
                    z + Math.sin(angle) * radius,
                    0.0D, 0.012D, 0.0D);
        }
        if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    x + (random.nextDouble() - 0.5D) * 0.9D,
                    y + 0.14D + random.nextDouble() * 0.34D,
                    z + (random.nextDouble() - 0.5D) * 0.9D,
                    0.0D, 0.0D, 0.0D);
        }
    }
}
