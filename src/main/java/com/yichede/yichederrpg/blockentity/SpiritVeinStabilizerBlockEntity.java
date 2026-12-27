package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.menu.SpiritVeinStabilizerMenu;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritvein.SpiritGuidingArrayNetwork;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritVeinStabilizerBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SLOT_POWDER = 0;
    public static final int SLOT_COUNT = 1;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_CHARGES = 2;
    public static final int DATA_STABILITY = 3;
    public static final int DATA_STATUS = 4;
    public static final int DATA_COUNT = 5;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_TUNING = 1;
    public static final int STATUS_NO_VEIN = 2;
    public static final int STATUS_STABLE = 3;
    public static final int STATUS_NEED_POWDER = 4;

    private static final int TUNE_TICKS = 160;
    private static final int STABILITY_PER_PULSE = 1;
    private static final int NORMAL_POWDER_CHARGES = 3;
    private static final int HIGH_PURITY_POWDER_CHARGES = 12;
    private static final int[] INSERT_SLOTS = new int[]{SLOT_POWDER};
    private static final int[] EMPTY_SLOTS = new int[0];

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int charges;
    private int cachedStability;
    private int status = STATUS_IDLE;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> TUNE_TICKS;
                case DATA_CHARGES -> charges;
                case DATA_STABILITY -> cachedStability;
                case DATA_STATUS -> status;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_PROGRESS -> progress = value;
                case DATA_CHARGES -> charges = value;
                case DATA_STABILITY -> cachedStability = value;
                case DATA_STATUS -> status = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SpiritVeinStabilizerBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SPIRIT_VEIN_STABILIZER.get(), pos, blockState);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritVeinStabilizerBlockEntity stabilizer) {
        if (level.isClientSide()) {
            return;
        }
        if (stabilizer.tickTuning()) {
            setChanged(level, pos, state);
        }
    }

    public static boolean isPowderFuel(ItemStack stack) {
        return stack.is(ModItems.SPIRIT_STONE_POWDER.get())
                || stack.is(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get());
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    private boolean tickTuning() {
        int oldProgress = progress;
        int oldCharges = charges;
        int oldStability = cachedStability;
        int oldStatus = status;

        if (!(level instanceof ServerLevel serverLevel)) {
            reset(STATUS_NO_VEIN);
            cachedStability = 0;
            return changed(oldProgress, oldCharges, oldStability, oldStatus);
        }

        SpiritVeinSavedData data = SpiritVeinSavedData.get(serverLevel);
        data.recoverAll(serverLevel);
        Optional<SpiritVein> veinOptional = findUsableVein(data, serverLevel);
        if (veinOptional.isEmpty()) {
            reset(STATUS_NO_VEIN);
            cachedStability = 0;
            return changed(oldProgress, oldCharges, oldStability, oldStatus);
        }

        SpiritVein vein = veinOptional.get();
        cachedStability = vein.stability();
        if (cachedStability >= 100) {
            reset(STATUS_STABLE);
            return changed(oldProgress, oldCharges, oldStability, oldStatus);
        }

        if (charges <= 0 && !loadPowder()) {
            reset(STATUS_NEED_POWDER);
            return changed(oldProgress, oldCharges, oldStability, oldStatus);
        }

        status = STATUS_TUNING;
        progress++;
        if (progress % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.95D, worldPosition.getZ() + 0.5D,
                    6, 0.35D, 0.22D, 0.35D, 0.02D);
        }

        if (progress >= TUNE_TICKS) {
            if (data.stabilize(vein, STABILITY_PER_PULSE, serverLevel.getGameTime())) {
                charges--;
                cachedStability = vein.stability();
                serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.55F, 1.55F);
                serverLevel.sendParticles(ParticleTypes.GLOW,
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 1.05D, worldPosition.getZ() + 0.5D,
                        12, 0.34D, 0.22D, 0.34D, 0.018D);
                recordMainQuestTuning(serverLevel);
            } else {
                status = STATUS_STABLE;
            }
            progress = 0;
        }

        return changed(oldProgress, oldCharges, oldStability, oldStatus);
    }

    private Optional<SpiritVein> findUsableVein(SpiritVeinSavedData data, ServerLevel level) {
        return SpiritGuidingArrayNetwork.findUsableVein(data, level, worldPosition);
    }

    private void recordMainQuestTuning(ServerLevel level) {
        AABB range = new AABB(worldPosition).inflate(12.0D);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, range)) {
            SpiritVeinMainQuestManager.recordStabilizerTuned(player);
        }
    }

    private boolean loadPowder() {
        ItemStack stack = items.get(SLOT_POWDER);
        if (stack.is(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get())) {
            stack.shrink(1);
            charges = HIGH_PURITY_POWDER_CHARGES;
            return true;
        }
        if (stack.is(ModItems.SPIRIT_STONE_POWDER.get())) {
            stack.shrink(1);
            charges = NORMAL_POWDER_CHARGES;
            return true;
        }
        return false;
    }

    private void reset(int nextStatus) {
        progress = 0;
        status = nextStatus;
    }

    private boolean changed(int oldProgress, int oldCharges, int oldStability, int oldStatus) {
        return oldProgress != progress || oldCharges != charges || oldStability != cachedStability || oldStatus != status;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_vein_stabilizer");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new SpiritVeinStabilizerMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("Progress", 0);
        charges = input.getIntOr("Charges", 0);
        cachedStability = input.getIntOr("CachedStability", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Progress", progress);
        output.putInt("Charges", charges);
        output.putInt("CachedStability", cachedStability);
        output.putInt("Status", status);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_POWDER && isPowderFuel(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? EMPTY_SLOTS : INSERT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return false;
    }
}
