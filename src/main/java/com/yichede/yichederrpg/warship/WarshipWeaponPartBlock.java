package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class WarshipWeaponPartBlock extends Block {

    public WarshipWeaponPartBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        WarshipWeaponStructure.Anchor anchor = WarshipWeaponStructure.findAnchor(level, pos);
        if (anchor == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.weapon_part",
                    Component.translatable("block.yichederrpg.warship_" + anchor.type().id())));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            WarshipWeaponStructure.Anchor anchor = WarshipWeaponStructure.findAnchor(level, pos);
            if (anchor != null) {
                WarshipWeaponStructure.dismantle(serverLevel, anchor.pos(), anchor.type(), anchor.facing());
                if (!player.preventsBlockDrops()) {
                    Block.popResource(level, anchor.pos(),
                            new ItemStack(WarshipContent.weaponItem(anchor.type())));
                }
                level.removeBlock(anchor.pos(), false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}
