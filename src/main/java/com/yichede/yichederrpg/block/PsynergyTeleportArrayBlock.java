package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.PsynergyTeleportArrayBlockEntity;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.teleport.PsynergyTeleportManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class PsynergyTeleportArrayBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.or(
            box(-16.0D, 0.0D, -8.0D, 32.0D, 4.0D, 24.0D),
            box(-8.0D, 0.0D, -16.0D, 24.0D, 4.0D, 32.0D),
            box(3.0D, 16.0D, 3.0D, 13.0D, 36.0D, 13.0D)
    );

    private final boolean broken;

    public PsynergyTeleportArrayBlock(boolean broken, BlockBehaviour.Properties properties) {
        super(properties);
        this.broken = broken;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }


    public boolean isBrokenArray() {
        return broken;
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
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return PsynergyTeleportManager.canPlaceArray(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack itemStack) {
        if (!level.isClientSide()) {
            PsynergyTeleportManager.installArrayParts(level, pos);
            if (!broken && level instanceof ServerLevel serverLevel) {
                PsynergyTeleportManager.registerArray(serverLevel, pos, state.getValue(FACING), false);
            }
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PsynergyTeleportArrayBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            PsynergyTeleportManager.open(serverPlayer, pos);
            player.awardStat(Stats.INTERACT_WITH_BEACON);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            PsynergyTeleportManager.removeArrayStructure((ServerLevel) level, pos, true);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (!PsynergyTeleportManager.isStructureSwapInProgress()) {
            PsynergyTeleportManager.removeArrayStructure(level, pos, false);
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
        long time = level.getGameTime();
        double phase = (pos.asLong() & 31L) * 0.11D;
        double coreY = pos.getY() + 1.78D + Math.sin(time * 0.12D + phase) * 0.08D;
        if (!broken && random.nextInt(2) == 0) {
            double angle = time * 0.18D + phase + random.nextDouble() * Math.PI * 0.5D;
            double radius = 0.55D + Math.sin(time * 0.07D + phase) * 0.06D;
            double x = pos.getX() + 0.5D + Math.cos(angle) * radius;
            double z = pos.getZ() + 0.5D + Math.sin(angle) * radius;
            level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    x, coreY, z, 0.0D, 0.012D, 0.0D);
            level.addParticle(net.minecraft.core.particles.ParticleTypes.PORTAL,
                    pos.getX() + 0.5D - Math.cos(angle) * radius * 0.55D,
                    coreY + 0.12D,
                    pos.getZ() + 0.5D - Math.sin(angle) * radius * 0.55D,
                    0.0D, 0.02D, 0.0D);
        }
        if (random.nextInt(broken ? 5 : 2) != 0) {
            return;
        }
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double radius = 0.85D + random.nextDouble() * 0.52D;
        double x = pos.getX() + 0.5D + Math.cos(angle) * radius;
        double z = pos.getZ() + 0.5D + Math.sin(angle) * radius;
        double y = pos.getY() + 0.18D + random.nextDouble() * (broken ? 0.7D : 1.8D);
        level.addParticle(broken ? net.minecraft.core.particles.ParticleTypes.SMOKE : net.minecraft.core.particles.ParticleTypes.PORTAL,
                x, y, z, 0.0D, 0.03D, 0.0D);
    }

    public static boolean isArrayBlock(BlockState state) {
        return state.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())
                || state.is(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }
}
