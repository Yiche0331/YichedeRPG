package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.chaos.ChaosFruitTreeGenerator;
import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosFruitTreePartBlock extends RotatedPillarBlock {

    public ChaosFruitTreePartBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (openNearbyCore(level, pos, player)) {
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        BlockPos wildTreeBase = findWildTreeBase(level, pos);
        if (wildTreeBase == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            openMigratedWildCore(level, wildTreeBase, player);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (openNearbyCore(level, pos, player)) {
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        BlockPos wildTreeBase = findWildTreeBase(level, pos);
        if (wildTreeBase != null) {
            if (!level.isClientSide()) {
                openMigratedWildCore(level, wildTreeBase, player);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.wild_chaos_tree.harvest_hint")
                            .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean openNearbyCore(Level level, BlockPos pos, Player player) {
        DormantChaosFruitTreeCoreBlockEntity core = findNearbyCore(level, pos);
        if (core == null) {
            return false;
        }
        if (!level.isClientSide()) {
            player.openMenu(core);
        }
        return true;
    }

    private static DormantChaosFruitTreeCoreBlockEntity findNearbyCore(Level level, BlockPos pos) {
        int minY = -ChaosFruitTreeGenerator.TRUNK_HEIGHT - 1;
        for (int dy = 1; dy >= minY; dy--) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    BlockPos candidate = pos.offset(dx, dy, dz);
                    if (level.getBlockEntity(candidate) instanceof DormantChaosFruitTreeCoreBlockEntity core) {
                        return core;
                    }
                }
            }
        }
        return null;
    }

    private static BlockPos findWildTreeBase(Level level, BlockPos clickedPos) {
        for (int dy = 0; dy >= -ChaosFruitTreeGenerator.TRUNK_HEIGHT; dy--) {
            int y = clickedPos.getY() + dy;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos center = new BlockPos(clickedPos.getX() + dx, y, clickedPos.getZ() + dz);
                    if (isTrunkLayer(level, center) && !isTrunkLayer(level, center.below())) {
                        return center;
                    }
                }
            }
        }
        return null;
    }

    private static boolean isTrunkLayer(Level level, BlockPos center) {
        for (int dx = -ChaosFruitTreeGenerator.TRUNK_RADIUS; dx <= ChaosFruitTreeGenerator.TRUNK_RADIUS; dx++) {
            for (int dz = -ChaosFruitTreeGenerator.TRUNK_RADIUS; dz <= ChaosFruitTreeGenerator.TRUNK_RADIUS; dz++) {
                if (!level.getBlockState(center.offset(dx, 0, dz))
                        .is(com.yichede.yichederrpg.registry.ModBlocks.CHAOS_FRUIT_TREE_LOG.get())) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void openMigratedWildCore(Level level, BlockPos base, Player player) {
        BlockState coreState = com.yichede.yichederrpg.registry.ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get()
                .defaultBlockState()
                .setValue(DormantChaosFruitTreeCoreBlock.AWAKENED, true)
                .setValue(DormantChaosFruitTreeCoreBlock.VITAL, false)
                .setValue(DormantChaosFruitTreeCoreBlock.GROWN, true)
                .setValue(DormantChaosFruitTreeCoreBlock.WILD, true);
        level.setBlock(base, coreState, 3);
        if (level.getBlockEntity(base) instanceof DormantChaosFruitTreeCoreBlockEntity core) {
            player.openMenu(core);
        }
    }
}
