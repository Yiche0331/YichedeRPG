package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.chaos.ChaosDaoFruitDropHighlighter;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosDaoFruitBlock extends Block {
    public static final BooleanProperty MATURE = BooleanProperty.create("mature");
    private static final VoxelShape SHAPE = Block.box(4.0D, 1.0D, 4.0D, 12.0D, 13.0D, 12.0D);

    public ChaosDaoFruitBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MATURE, false));
    }


    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MATURE);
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
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(MATURE)) {
            if (random.nextInt(4) == 0) {
                level.setBlock(pos, state.setValue(MATURE, true), 3);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.35F, 1.35F);
            }
            return;
        }
        if (random.nextInt(16) == 0) {
            dropFruit(level, pos);
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!state.getValue(MATURE)) {
            if (!level.isClientSide()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                        net.minecraft.network.chat.Component.translatable(
                                "message.yichederrpg.wild_chaos_tree.fruit_unripe")
                                .withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack fruit = new ItemStack(ModItems.CHAOS_DAO_FRUIT.get());
        if (!player.addItem(fruit)) {
            player.drop(fruit, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.45F, 1.1F);
        level.removeBlock(pos, false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(MATURE) || random.nextInt(4) != 0) {
            return;
        }
        level.addParticle(ParticleTypes.PORTAL,
                pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.35D,
                pos.getY() + 0.55D + random.nextDouble() * 0.35D,
                pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.35D,
                0.0D, 0.01D, 0.0D);
    }

    private static void dropFruit(ServerLevel level, BlockPos pos) {
        ChaosDaoFruitDropHighlighter.dropMarkedFruit(level, pos);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 0.5F, 0.9F);
    }
}
