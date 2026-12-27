package com.yichede.yichederrpg.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class CondensedChestBlockEntity extends ChestBlockEntity {
    private static final int EVENT_SET_OPEN_COUNT = 1;
    private NonNullList<ItemStack> items = NonNullList.withSize(StorageChestTier.QIANKUN_I.slots(), ItemStack.EMPTY);
    private final ChestLidController chestLidController = new ChestLidController();
    private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState blockState) {
            if (blockState.getBlock() instanceof ChestBlock chestBlock) {
                playSound(level, pos, blockState, chestBlock.getOpenChestSound());
            }
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState blockState) {
            if (blockState.getBlock() instanceof ChestBlock chestBlock) {
                playSound(level, pos, blockState, chestBlock.getCloseChestSound());
            }
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState blockState, int previous, int current) {
            signalOpenCount(level, pos, blockState, previous, current);
        }

        @Override
        public boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof CondensedChestMenu menu
                    && menu.usesContainer(CondensedChestBlockEntity.this);
        }
    };

    public CondensedChestBlockEntity(BlockPos pos, BlockState state) {
        super(com.yichede.yichederrpg.registry.ModBlockEntities.CONDENSED_CHEST.get(), pos, state);
        resizeItems(tier().slots());
    }

    public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, CondensedChestBlockEntity entity) {
        entity.chestLidController.tickLid();
    }

    public StorageChestTier tier() {
        Block block = getBlockState().getBlock();
        if (block instanceof CondensedChestBlock condensedChestBlock) {
            return condensedChestBlock.tier();
        }
        return StorageChestTier.QIANKUN_I;
    }

    private void resizeItems(int size) {
        if (items.size() == size) {
            return;
        }
        NonNullList<ItemStack> resized = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(items.size(), resized.size()); i++) {
            resized.set(i, items.get(i));
        }
        items = resized;
    }

    @Override
    public int getContainerSize() {
        return tier().slots();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(tier().translationKey());
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        resizeItems(getContainerSize());
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
        resizeItems(getContainerSize());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(input)) {
            ContainerHelper.loadAllItems(input, items);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!trySaveLootTable(output)) {
            ContainerHelper.saveAllItems(output, items);
        }
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new CondensedChestMenu(id, inventory, this);
    }

    @Override
    public void writeClientSideData(net.minecraft.server.level.ServerPlayer player, AbstractContainerMenu menu,
                                    net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(getContainerSize());
    }

    @Override
    public boolean triggerEvent(int b0, int b1) {
        if (b0 == EVENT_SET_OPEN_COUNT) {
            chestLidController.shouldBeOpen(b1 > 0);
            return true;
        }
        return super.triggerEvent(b0, b1);
    }

    @Override
    public void startOpen(ContainerUser containerUser) {
        if (!remove && !containerUser.getLivingEntity().isSpectator()) {
            openersCounter.incrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState(),
                    containerUser.getContainerInteractionRange());
        }
    }

    @Override
    public void stopOpen(ContainerUser containerUser) {
        if (!remove && !containerUser.getLivingEntity().isSpectator()) {
            openersCounter.decrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState());
        }
    }

    @Override
    public List<ContainerUser> getEntitiesWithContainerOpen() {
        return openersCounter.getEntitiesWithContainerOpen(getLevel(), getBlockPos());
    }

    @Override
    public float getOpenNess(float partialTick) {
        return chestLidController.getOpenness(partialTick);
    }

    @Override
    public void recheckOpen() {
        if (!remove) {
            openersCounter.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
        }
    }

    public static int getOpenCount(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof CondensedChestBlockEntity chest) {
            return chest.openersCounter.getOpenerCount();
        }
        return 0;
    }

    private static void playSound(Level level, BlockPos pos, BlockState state, SoundEvent sound) {
        ChestType type = state.getValue(ChestBlock.TYPE);
        if (type == ChestType.LEFT) {
            return;
        }
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        if (type == ChestType.RIGHT) {
            Direction direction = ChestBlock.getConnectedDirection(state);
            x += direction.getStepX() * 0.5D;
            z += direction.getStepZ() * 0.5D;
        }
        level.playSound(null, x, y, z, sound, SoundSource.BLOCKS, 0.5F,
                level.getRandom().nextFloat() * 0.1F + 0.9F);
    }

    public static boolean contains(Container container, CondensedChestBlockEntity chest) {
        return container == chest || container instanceof CompoundContainer compound && compound.contains(chest);
    }
}
