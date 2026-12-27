package com.yichede.yichederrpg.storage;

import com.yichede.yichederrpg.registry.ModBlockEntities;
import it.unimi.dsi.fastutil.floats.Float2FloatFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class CondensedChestBlock extends ChestBlock {
    private static final ThreadLocal<Boolean> SUPPRESS_DROPS = ThreadLocal.withInitial(() -> false);
    private final StorageChestTier tier;

    public CondensedChestBlock(StorageChestTier tier, BlockBehaviour.Properties properties) {
        super(() -> ModBlockEntities.CONDENSED_CHEST.get(), SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE, properties);
        this.tier = tier;
    }


    public StorageChestTier tier() {
        return tier;
    }

    public static void runWithoutDrops(Runnable action) {
        boolean previous = SUPPRESS_DROPS.get();
        SUPPRESS_DROPS.set(true);
        try {
            action.run();
        } finally {
            SUPPRESS_DROPS.set(previous);
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CondensedChestBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModBlockEntities.CONDENSED_CHEST.get(),
                CondensedChestBlockEntity::lidAnimateTick) : null;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (!SUPPRESS_DROPS.get() && level.getBlockEntity(pos) instanceof CondensedChestBlockEntity chest) {
            Containers.dropContents(level, pos, chest);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }

    @Override
    protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return this.combine(state, level, pos, false).apply(menuProviderCombiner()).orElse(null);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            MenuProvider menuProvider = getMenuProvider(state, level, pos);
            if (menuProvider != null) {
                com.yichede.yichederrpg.platform.RpgMenuBridge.open(serverPlayer, menuProvider);
                player.awardStat(getOpenChestStat());
                PiglinAi.angerNearbyPiglins(serverLevel, player, true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private DoubleBlockCombiner.Combiner<ChestBlockEntity, Optional<MenuProvider>> menuProviderCombiner() {
        return new DoubleBlockCombiner.Combiner<>() {
            @Override
            public Optional<MenuProvider> acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
                if (!(first instanceof CondensedChestBlockEntity firstChest)
                        || !(second instanceof CondensedChestBlockEntity secondChest)) {
                    return Optional.empty();
                }
                Container container = new CompoundContainer(firstChest, secondChest);
                return Optional.of(new MenuProvider() {
                    @Override
                    public void writeClientSideData(ServerPlayer player, AbstractContainerMenu menu,
                                                    net.minecraft.network.RegistryFriendlyByteBuf buffer) {
                        buffer.writeVarInt(container.getContainerSize());
                    }

                    @Override
                    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                        if (firstChest.canOpen(player) && secondChest.canOpen(player)) {
                            firstChest.unpackLootTable(player);
                            secondChest.unpackLootTable(player);
                            return new CondensedChestMenu(id, inventory, container);
                        }
                        Direction connectedDirection = ChestBlock.getConnectedDirection(firstChest.getBlockState());
                        Vec3 center = Vec3.atCenterOf(firstChest.getBlockPos())
                                .add(connectedDirection.getStepX() / 2.0D, 0.0D, connectedDirection.getStepZ() / 2.0D);
                        BaseContainerBlockEntity.sendChestLockedNotifications(center, player, getDisplayName());
                        return null;
                    }

                    @Override
                    public Component getDisplayName() {
                        if (firstChest.hasCustomName()) {
                            return firstChest.getDisplayName();
                        }
                        if (secondChest.hasCustomName()) {
                            return secondChest.getDisplayName();
                        }
                        return Component.translatable(tier.doubleTranslationKey());
                    }
                });
            }

            @Override
            public Optional<MenuProvider> acceptSingle(ChestBlockEntity single) {
                return single instanceof CondensedChestBlockEntity ? Optional.of(single) : Optional.empty();
            }

            @Override
            public Optional<MenuProvider> acceptNone() {
                return Optional.empty();
            }
        };
    }

    public static DoubleBlockCombiner.Combiner<ChestBlockEntity, Float2FloatFunction> opennessCombiner(LidBlockEntity entity) {
        return new DoubleBlockCombiner.Combiner<>() {
            @Override
            public Float2FloatFunction acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
                return partialTick -> Math.max(first.getOpenNess(partialTick), second.getOpenNess(partialTick));
            }

            @Override
            public Float2FloatFunction acceptSingle(ChestBlockEntity single) {
                return single::getOpenNess;
            }

            @Override
            public Float2FloatFunction acceptNone() {
                return entity::getOpenNess;
            }
        };
    }
}
