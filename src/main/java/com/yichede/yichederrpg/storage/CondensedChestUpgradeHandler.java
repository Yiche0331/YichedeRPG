package com.yichede.yichederrpg.storage;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class CondensedChestUpgradeHandler {
    private CondensedChestUpgradeHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(event.getHand());
        if (!(held.getItem() instanceof ChestUpgradeItem upgradeItem)) {
            return;
        }

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!isChestLike(state)) {
            return;
        }

        StorageChestTier targetTier = upgradeItem.targetTier();
        if (!matchesSource(targetTier, state)) {
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.condensed_chest.wrong_tier"), true);
            consumeEvent(event);
            return;
        }

        UpgradePlan plan = createUpgradePlan(level, pos, state, targetTier, availableUpgradeItems(player, held));
        int required = plan.requiredItems();
        if (!player.getAbilities().instabuild && held.getCount() < required) {
            RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.condensed_chest.need_upgrade_items", required), true);
            consumeEvent(event);
            return;
        }

        List<UpgradeSnapshot> snapshots = new ArrayList<>();
        for (BlockPos targetPos : plan.positions()) {
            BlockState oldState = level.getBlockState(targetPos);
            if (!matchesSource(targetTier, oldState)) {
                RpgPlayerBridge.sendClientMessage(player,
                        Component.translatable("message.yichederrpg.condensed_chest.invalid_double"), true);
                consumeEvent(event);
                return;
            }
            BlockEntity blockEntity = level.getBlockEntity(targetPos);
            if (blockEntity instanceof RandomizableContainerBlockEntity randomizable) {
                randomizable.unpackLootTable(player);
            }
            DataComponentMap components = blockEntity == null ? DataComponentMap.EMPTY : blockEntity.collectComponents();
            if (blockEntity instanceof Container container) {
                container.clearContent();
            }
            snapshots.add(new UpgradeSnapshot(targetPos.immutable(), oldState, components));
        }

        Block targetBlock = targetTier.blockSupplier().get();
        CondensedChestBlock.runWithoutDrops(() -> {
            for (BlockPos splitPos : plan.splitPositions()) {
                splitDoubleHalf(level, splitPos);
            }
            for (UpgradeSnapshot snapshot : snapshots) {
                level.setBlock(snapshot.pos(), targetState(targetBlock, snapshot.state(), plan.splitDouble()), 3);
            }
            for (UpgradeSnapshot snapshot : snapshots) {
                applyComponents(level, snapshot.pos(), snapshot.components());
            }
        });

        if (!player.getAbilities().instabuild) {
            held.shrink(required);
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 1.25F);
        RpgPlayerBridge.sendClientMessage(player,
                Component.translatable("message.yichederrpg.condensed_chest.upgraded",
                        Component.translatable(targetTier.translationKey())), true);
        consumeEvent(event);
    }

    private static UpgradePlan createUpgradePlan(ServerLevel level, BlockPos pos, BlockState state,
                                                 StorageChestTier targetTier, int availableItems) {
        List<BlockPos> positions = new ArrayList<>();
        List<BlockPos> splitPositions = new ArrayList<>();
        positions.add(pos);
        boolean doubleState = state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
        if (doubleState) {
            BlockPos connected = ChestBlock.getConnectedBlockPos(pos, state);
            BlockState connectedState = level.getBlockState(connected);
            boolean connectedDouble = connectedState.hasProperty(ChestBlock.TYPE)
                    && connectedState.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
            boolean canUpgradeConnected = connectedDouble && matchesSource(targetTier, connectedState);
            if (availableItems >= 2 && canUpgradeConnected) {
                positions.add(connected);
            } else if (connectedDouble) {
                splitPositions.add(connected);
            }
        }
        return new UpgradePlan(positions, splitPositions, doubleState && positions.size() == 1);
    }

    private static int availableUpgradeItems(Player player, ItemStack held) {
        return player.getAbilities().instabuild ? Integer.MAX_VALUE : held.getCount();
    }

    private static boolean isChestLike(BlockState state) {
        return state.is(Blocks.CHEST) || state.getBlock() instanceof CondensedChestBlock;
    }

    private static boolean matchesSource(StorageChestTier targetTier, BlockState state) {
        StorageChestTier previous = targetTier.previous();
        if (previous == null) {
            return state.is(Blocks.CHEST);
        }
        return state.getBlock() instanceof CondensedChestBlock chestBlock && chestBlock.tier() == previous;
    }

    private static BlockState targetState(Block targetBlock, BlockState oldState, boolean forceSingle) {
        BlockState targetState = targetBlock.defaultBlockState();
        if (oldState.hasProperty(ChestBlock.FACING) && targetState.hasProperty(ChestBlock.FACING)) {
            targetState = targetState.setValue(ChestBlock.FACING, oldState.getValue(ChestBlock.FACING));
        }
        if (oldState.hasProperty(ChestBlock.TYPE) && targetState.hasProperty(ChestBlock.TYPE)) {
            targetState = targetState.setValue(ChestBlock.TYPE,
                    forceSingle ? ChestType.SINGLE : oldState.getValue(ChestBlock.TYPE));
        }
        if (oldState.hasProperty(ChestBlock.WATERLOGGED) && targetState.hasProperty(ChestBlock.WATERLOGGED)) {
            targetState = targetState.setValue(ChestBlock.WATERLOGGED, oldState.getValue(ChestBlock.WATERLOGGED));
        }
        return targetState;
    }

    private static void splitDoubleHalf(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            level.setBlock(pos, state.setValue(ChestBlock.TYPE, ChestType.SINGLE), 3);
        }
    }

    private static void applyComponents(ServerLevel level, BlockPos pos, DataComponentMap components) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return;
        }
        ItemStack carrier = new ItemStack(level.getBlockState(pos).getBlock().asItem());
        carrier.applyComponents(components);
        blockEntity.applyComponentsFromItemStack(carrier);
        blockEntity.setChanged();
    }

    private static void consumeEvent(PlayerInteractEvent.RightClickBlock event) {
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    private record UpgradePlan(List<BlockPos> positions, List<BlockPos> splitPositions, boolean splitDouble) {
        private int requiredItems() {
            return positions.size();
        }
    }

    private record UpgradeSnapshot(BlockPos pos, BlockState state, DataComponentMap components) {
    }
}
