package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.menu.SpiritGatheringPlatformMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritGuidingArrayNetwork;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVeinTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritGatheringPlatformBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, GeoBlockEntity {
    public static final int OUTPUT_START = 0;
    public static final int OUTPUT_COUNT = 6;
    public static final int OUTPUT_END = OUTPUT_START + OUTPUT_COUNT;
    public static final int SLOT_OUTPUT = OUTPUT_START;
    public static final int SLOT_COUNT = OUTPUT_END;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_VEIN_TIER = 3;
    public static final int DATA_VEIN_AURA = 4;
    public static final int DATA_VEIN_MAX_AURA = 5;
    public static final int DATA_OUTPUT_TIER = 6;
    public static final int DATA_COUNT = 7;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_GATHERING = 1;
    public static final int STATUS_NO_VEIN = 2;
    public static final int STATUS_VEIN_EXHAUSTED = 3;
    public static final int STATUS_OUTPUT_FULL = 4;
    public static final int STATUS_PLATFORM_LIMIT = 5;

    private static final int MAX_PLATFORMS_PER_VEIN = 8;
    private static final long MAX_OFFLINE_GATHER_TICKS = 36_000L;
    private static final int[] OUTPUT_SLOTS = new int[]{
            OUTPUT_START,
            OUTPUT_START + 1,
            OUTPUT_START + 2,
            OUTPUT_START + 3,
            OUTPUT_START + 4,
            OUTPUT_START + 5
    };
    private static final RawAnimation IDLE_ANIMATION =
            RawAnimation.begin().thenLoop("animation.yichederrpg.spirit_gathering_platform.idle");

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int status = STATUS_IDLE;
    private SpiritVeinTier pendingOutputTier = SpiritVeinTier.LOW;
    private SpiritVeinTier cachedVeinTier = SpiritVeinTier.LOW;
    private int cachedAura;
    private int cachedMaxAura;
    private long lastGatherGameTime = -1L;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> gatherTicks(pendingOutputTier);
                case DATA_STATUS -> status;
                case DATA_VEIN_TIER -> cachedVeinTier.ordinal();
                case DATA_VEIN_AURA -> cachedAura;
                case DATA_VEIN_MAX_AURA -> cachedMaxAura;
                case DATA_OUTPUT_TIER -> pendingOutputTier.ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_PROGRESS -> progress = value;
                case DATA_STATUS -> status = value;
                case DATA_VEIN_TIER -> cachedVeinTier = tierByOrdinal(value);
                case DATA_VEIN_AURA -> cachedAura = value;
                case DATA_VEIN_MAX_AURA -> cachedMaxAura = value;
                case DATA_OUTPUT_TIER -> pendingOutputTier = tierByOrdinal(value);
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SpiritGatheringPlatformBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SPIRIT_GATHERING_PLATFORM.get(), pos, blockState);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritGatheringPlatformBlockEntity platform) {
        if (level.isClientSide()) {
            return;
        }
        if (platform.tickGathering()) {
            setChanged(level, pos, state);
        }
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    private boolean tickGathering() {
        int oldProgress = progress;
        int oldStatus = status;
        SpiritVeinTier oldOutputTier = pendingOutputTier;
        long oldLastGatherGameTime = lastGatherGameTime;

        if (!(level instanceof ServerLevel serverLevel)) {
            resetProgress(STATUS_NO_VEIN);
            return changed(oldProgress, oldStatus, oldOutputTier, oldLastGatherGameTime);
        }

        long elapsedTicks = claimElapsedGatherTicks(serverLevel);
        SpiritVeinSavedData data = SpiritVeinSavedData.get(serverLevel);
        data.recoverAll(serverLevel);
        Optional<SpiritVein> veinOptional = findUsableVein(data, serverLevel);
        if (veinOptional.isEmpty()) {
            cachedAura = 0;
            cachedMaxAura = 0;
            resetProgress(STATUS_NO_VEIN);
            return changed(oldProgress, oldStatus, oldOutputTier, oldLastGatherGameTime);
        }

        SpiritVein vein = veinOptional.get();
        cachedVeinTier = vein.tier();
        cachedAura = vein.aura();
        cachedMaxAura = vein.tier().maxAura();

        if (!data.registerGatheringPlatform(vein, serverLevel, worldPosition, MAX_PLATFORMS_PER_VEIN)) {
            resetProgress(STATUS_PLATFORM_LIMIT);
            return changed(oldProgress, oldStatus, oldOutputTier, oldLastGatherGameTime);
        }

        status = STATUS_GATHERING;
        boolean completedAny = advanceGathering(serverLevel, data, vein, elapsedTicks);
        if (status == STATUS_GATHERING && progress % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.95D, worldPosition.getZ() + 0.5D,
                    8, 0.35D, 0.2D, 0.35D, 0.02D);
        }
        if (completedAny) {
            serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.25F);
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                    10, 0.25D, 0.2D, 0.25D, 0.03D);
        }

        return changed(oldProgress, oldStatus, oldOutputTier, oldLastGatherGameTime);
    }

    private Optional<SpiritVein> findUsableVein(SpiritVeinSavedData data, ServerLevel level) {
        return SpiritGuidingArrayNetwork.findUsableVein(data, level, worldPosition);
    }

    private long claimElapsedGatherTicks(ServerLevel level) {
        long now = level.getGameTime();
        if (lastGatherGameTime < 0L || lastGatherGameTime > now) {
            lastGatherGameTime = now;
            return 1L;
        }
        long elapsed = now - lastGatherGameTime;
        lastGatherGameTime = now;
        if (elapsed <= 0L) {
            return 1L;
        }
        return Math.min(elapsed, MAX_OFFLINE_GATHER_TICKS);
    }

    private boolean advanceGathering(ServerLevel serverLevel, SpiritVeinSavedData data, SpiritVein vein, long ticks) {
        long remainingTicks = Math.max(1L, ticks);
        boolean completedAny = false;
        while (remainingTicks > 0L) {
            if (progress <= 0) {
                Optional<SpiritVeinTier> nextTier = selectOutputTier(serverLevel, vein);
                if (nextTier.isEmpty()) {
                    resetProgress(STATUS_VEIN_EXHAUSTED);
                    return completedAny;
                }
                pendingOutputTier = nextTier.get();
            }

            if (!canOutput(pendingOutputTier)) {
                resetProgress(STATUS_OUTPUT_FULL);
                return completedAny;
            }

            int auraCost = SpiritStoneItem.auraCost(pendingOutputTier);
            if (vein.aura() < auraCost) {
                resetProgress(STATUS_VEIN_EXHAUSTED);
                return completedAny;
            }

            int totalTicks = gatherTicks(pendingOutputTier);
            int neededTicks = totalTicks - progress;
            if (neededTicks > 0) {
                long advancedTicks = Math.min(remainingTicks, neededTicks);
                progress += (int) advancedTicks;
                remainingTicks -= advancedTicks;
                if (progress < totalTicks) {
                    break;
                }
            }

            int extracted = data.extractAura(vein, auraCost, serverLevel);
            if (extracted < auraCost) {
                resetProgress(STATUS_VEIN_EXHAUSTED);
                return completedAny;
            }
            addOutput(pendingOutputTier);
            cachedAura = vein.aura();
            progress = 0;
            completedAny = true;
        }
        return completedAny;
    }

    private Optional<SpiritVeinTier> selectOutputTier(ServerLevel level, SpiritVein vein) {
        SpiritVeinTier rolled = rollOutputTier(level, vein.tier());
        while (true) {
            if (vein.aura() >= SpiritStoneItem.auraCost(rolled)) {
                return Optional.of(rolled);
            }
            SpiritVeinTier degraded = lowerTier(rolled);
            if (degraded == rolled) {
                return vein.aura() >= SpiritStoneItem.auraCost(SpiritVeinTier.LOW) ? Optional.of(SpiritVeinTier.LOW) : Optional.empty();
            }
            rolled = degraded;
        }
    }

    private SpiritVeinTier rollOutputTier(ServerLevel level, SpiritVeinTier veinTier) {
        int roll = level.getRandom().nextInt(100);
        return switch (veinTier) {
            case LOW -> SpiritVeinTier.LOW;
            case MID -> roll < 20 ? SpiritVeinTier.MID : SpiritVeinTier.LOW;
            case HIGH -> roll < 15 ? SpiritVeinTier.HIGH : roll < 80 ? SpiritVeinTier.MID : SpiritVeinTier.LOW;
            case PEAK -> roll < 15 ? SpiritVeinTier.PEAK : roll < 75 ? SpiritVeinTier.HIGH : SpiritVeinTier.MID;
            case HEAVENLY -> roll < 10 ? SpiritVeinTier.HEAVENLY : roll < 65 ? SpiritVeinTier.PEAK : SpiritVeinTier.HIGH;
        };
    }

    private SpiritVeinTier lowerTier(SpiritVeinTier tier) {
        return switch (tier) {
            case HEAVENLY -> SpiritVeinTier.PEAK;
            case PEAK -> SpiritVeinTier.HIGH;
            case HIGH -> SpiritVeinTier.MID;
            case MID -> SpiritVeinTier.LOW;
            case LOW -> SpiritVeinTier.LOW;
        };
    }

    private boolean canOutput(SpiritVeinTier tier) {
        for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
            ItemStack output = items.get(slot);
            if (output.isEmpty()) {
                return true;
            }
            if (output.is(SpiritStoneItem.itemForTier(tier).get()) && output.getCount() < output.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    private void addOutput(SpiritVeinTier tier) {
        for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
            ItemStack output = items.get(slot);
            if (output.is(SpiritStoneItem.itemForTier(tier).get()) && output.getCount() < output.getMaxStackSize()) {
                output.grow(1);
                return;
            }
        }
        for (int slot = OUTPUT_START; slot < OUTPUT_END; slot++) {
            if (items.get(slot).isEmpty()) {
                items.set(slot, new ItemStack(SpiritStoneItem.itemForTier(tier).get()));
                return;
            }
        }
    }

    private void resetProgress(int newStatus) {
        progress = 0;
        status = newStatus;
    }

    private boolean changed(int oldProgress, int oldStatus, SpiritVeinTier oldOutputTier, long oldLastGatherGameTime) {
        return oldProgress != progress || oldStatus != status || oldOutputTier != pendingOutputTier
                || oldLastGatherGameTime < 0L
                || Math.abs(lastGatherGameTime - oldLastGatherGameTime) >= 200L;
    }

    private static int gatherTicks(SpiritVeinTier tier) {
        return switch (tier) {
            case LOW -> 400;
            case MID -> 600;
            case HIGH -> 800;
            case PEAK -> 1_000;
            case HEAVENLY -> 1_200;
        };
    }

    private SpiritVeinTier tierByOrdinal(int ordinal) {
        SpiritVeinTier[] values = SpiritVeinTier.values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }

    @Override
    protected Component getDefaultName() {
        return Component.literal("引靈台");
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
        return new SpiritGatheringPlatformMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("Progress", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
        pendingOutputTier = tierByOrdinal(input.getIntOr("PendingOutputTier", SpiritVeinTier.LOW.ordinal()));
        lastGatherGameTime = input.getLong("LastGatherGameTime").orElse(-1L);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Progress", progress);
        output.putInt("Status", status);
        output.putInt("PendingOutputTier", pendingOutputTier.ordinal());
        output.putLong("LastGatherGameTime", lastGatherGameTime);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : new int[0];
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot >= OUTPUT_START && slot < OUTPUT_END;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE_ANIMATION)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
