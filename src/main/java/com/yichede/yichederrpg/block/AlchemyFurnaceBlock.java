package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.alchemy.AlchemyFurnaceTier;
import com.yichede.yichederrpg.blockentity.AlchemyFurnaceBlockEntity;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class AlchemyFurnaceBlock extends BaseEntityBlock {
    public static final IntegerProperty DAMAGE = IntegerProperty.create("damage", 0, 3);
    private static final VoxelShape SHAPE = Shapes.or(
            box(2.0D, 0.0D, 2.0D, 5.0D, 3.0D, 5.0D),
            box(11.0D, 0.0D, 2.0D, 14.0D, 3.0D, 5.0D),
            box(2.0D, 0.0D, 11.0D, 5.0D, 3.0D, 14.0D),
            box(11.0D, 0.0D, 11.0D, 14.0D, 3.0D, 14.0D),
            box(3.0D, 2.0D, 3.0D, 13.0D, 12.0D, 13.0D),
            box(2.0D, 12.0D, 2.0D, 14.0D, 14.0D, 14.0D),
            box(5.0D, 13.0D, 5.0D, 11.0D, 16.0D, 11.0D),
            box(0.0D, 7.0D, 5.0D, 16.0D, 11.0D, 11.0D));

    private final AlchemyFurnaceTier tier;

    public AlchemyFurnaceBlock(AlchemyFurnaceTier tier, BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any().setValue(DAMAGE, 0));
    }


    public AlchemyFurnaceTier tier() {
        return tier;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(DAMAGE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlchemyFurnaceBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.ALCHEMY_FURNACE.get(), AlchemyFurnaceBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof AlchemyFurnaceBlockEntity furnace) {
            player.openMenu(furnace);
            player.awardStat(Stats.INTERACT_WITH_FURNACE);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof AlchemyFurnaceBlockEntity furnace) {
            Containers.dropContents(level, pos, furnace);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
