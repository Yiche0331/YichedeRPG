package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import com.yichede.yichederrpg.item.ChaosGourdItem;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class DormantChaosFruitTreeCoreBlock extends BaseEntityBlock {
    public static final BooleanProperty AWAKENED = BooleanProperty.create("awakened");
    public static final BooleanProperty VITAL = BooleanProperty.create("vital");
    public static final BooleanProperty GROWN = BooleanProperty.create("grown");
    public static final BooleanProperty WILD = BooleanProperty.create("wild");
    private static final VoxelShape SHAPE = Shapes.or(
            box(1, 0, 1, 15, 5, 15),
            box(2, 5, 2, 14, 10, 14),
            box(5, 10, 5, 11, 15, 11)
    );

    public DormantChaosFruitTreeCoreBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(AWAKENED, false)
                .setValue(VITAL, false)
                .setValue(GROWN, false)
                .setValue(WILD, false));
    }


    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(GROWN) ? Shapes.block() : SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DormantChaosFruitTreeCoreBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.DORMANT_CHAOS_FRUIT_TREE_CORE.get(),
                DormantChaosFruitTreeCoreBlockEntity::serverTick);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AWAKENED, VITAL, GROWN, WILD);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof ChaosGourdItem
                && level.getBlockEntity(pos) instanceof DormantChaosFruitTreeCoreBlockEntity core) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            core.absorbChaosGourd(player, stack);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof DormantChaosFruitTreeCoreBlockEntity core)) {
            return InteractionResult.CONSUME;
        }
        player.openMenu(core);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean vital = state.getValue(AWAKENED) && state.getValue(VITAL);
        if (random.nextInt(vital ? 2 : 5) != 0) return;
        double angle = random.nextDouble() * Math.TAU;
        boolean grown = state.getValue(GROWN);
        double radius = grown ? 2.3D : 0.47D;
        level.addParticle(vital ? ModParticles.RPG_SPIRIT_MOTE.get() : ModParticles.RPG_ARCANE_MOTE.get(),
                pos.getX() + 0.5D + radius * Math.cos(angle), pos.getY() + (grown ? 1.1D : 0.4D),
                pos.getZ() + 0.5D + radius * Math.sin(angle),
                -0.014D * Math.sin(angle), 0.024D, 0.014D * Math.cos(angle));
    }
}
