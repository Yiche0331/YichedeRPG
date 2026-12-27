package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;

public final class WarshipEngineBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    private final WarshipEngineTier tier;

    public WarshipEngineBlock(WarshipEngineTier tier, BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public WarshipEngineTier tier() {
        return tier;
    }


    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    public Direction outletDirection(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarshipEngineBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (SpiritStoneItem.fuelTicks(stack) <= 0) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!(level.getBlockEntity(pos) instanceof WarshipEngineBlockEntity engine)) {
            return InteractionResult.PASS;
        }
        if (SpiritStoneItem.fuelTicks(stack) > 0) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(Component.translatable(
                        "message.yichederrpg.warship.use_core_for_fuel"));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WarshipEngineBlockEntity engine)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player.isShiftKeyDown()) {
            ItemStack extracted = engine.extractAll();
            if (!extracted.isEmpty() && !player.getInventory().add(extracted)) {
                player.drop(extracted, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        } else if (!level.isClientSide()) {
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.engine_status",
                    tier.thrust()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof WarshipEngineBlockEntity engine) {
            ItemStack fuel = engine.extractAll();
            if (!fuel.isEmpty()) {
                Block.popResource(level, pos, fuel);
            }
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0 && level.getBlockEntity(pos) instanceof WarshipEngineBlockEntity engine
                && engine.hasFuel()) {
            level.addParticle(ModParticles.RPG_QI_STREAM.get(),
                    pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D,
                    0.0D, -0.035D, 0.0D);
        }
    }
}
