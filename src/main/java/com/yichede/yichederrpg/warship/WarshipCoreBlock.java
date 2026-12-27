package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class WarshipCoreBlock extends BaseEntityBlock {

    public WarshipCoreBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarshipCoreBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (SpiritStoneItem.fuelTicks(stack) <= 0) {
            // PASS skips the block's empty-hand interaction in 26.2, even for an empty stack.
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.getBlockEntity(pos) instanceof WarshipCoreBlockEntity core) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                    && player.isShiftKeyDown() && core.attachedShipId() != null
                    && serverPlayer.level().getEntity(core.attachedShipId()) instanceof SpiritWarshipEntity ship
                    && ship.isDisabled()) {
                int repair = Math.max(250, SpiritStoneItem.fuelTicks(stack) / 10);
                if (ship.repairIntegrity(repair)) {
                    stack.shrink(1);
                    player.sendSystemMessage(Component.translatable(
                            "message.yichederrpg.warship.integrity_repaired",
                            ship.integrity(), ship.maxIntegrity()));
                }
                return InteractionResult.SUCCESS;
            }
            if (!level.isClientSide() && core.insertOneStone(stack)) {
                player.sendSystemMessage(Component.translatable(
                        "message.yichederrpg.warship.core_stone_inserted", core.availableEnergyUnits()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof WarshipCoreBlockEntity core) {
            if (player.isShiftKeyDown() && core.attachedShipId() != null
                    && serverPlayer.level().getEntity(core.attachedShipId()) instanceof SpiritWarshipEntity ship
                    && ship.isDisabled()) {
                ship.tryReactivate(serverPlayer);
                return InteractionResult.SUCCESS_SERVER;
            }
            WarshipAssemblyController.refreshForMenu(core);
            serverPlayer.openMenu(core);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
                                               boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof WarshipCoreBlockEntity core) {
            Containers.dropContents(level, pos, core);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            level.addParticle(ModParticles.RPG_SPIRIT_MOTE.get(),
                    pos.getX() + 0.5D, pos.getY() + 0.7D, pos.getZ() + 0.5D,
                    (random.nextDouble() - 0.5D) * 0.02D, 0.025D,
                    (random.nextDouble() - 0.5D) * 0.02D);
        }
    }
}
