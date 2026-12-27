package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class WarshipShieldPartBlock extends Block {

    public WarshipShieldPartBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        BlockPos anchor = WarshipShieldStructure.findAnchor(level, pos);
        if (anchor == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.shield_part"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            BlockPos anchor = WarshipShieldStructure.findAnchor(level, pos);
            if (anchor != null) {
                WarshipShieldStructure.dismantle(serverLevel, anchor);
                if (!player.preventsBlockDrops()) {
                    Block.popResource(level, anchor,
                            new ItemStack(WarshipContent.SHIELD_GENERATOR_ITEM.get()));
                }
                level.removeBlock(anchor, false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
