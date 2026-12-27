package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.alchemy.SpiritFarmlandManager;
import com.yichede.yichederrpg.block.HerbCropBlock;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.menu.SpiritFarmlandInfuserMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritFarmlandInfuserBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SLOT_POWDER = 0;
    public static final int SLOT_COUNT = 1;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_CHARGES = 2;
    public static final int DATA_STATUS = 3;
    public static final int DATA_LIQUID_COST = 4;
    public static final int DATA_COUNT = 5;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_INFUSING = 1;
    public static final int STATUS_NEED_POWDER = 2;
    public static final int STATUS_NO_TARGET = 3;
    public static final int STATUS_NEED_LIQUID = 4;

    public static final int RANGE = 5;
    private static final int Y_RANGE = 1;
    private static final int PULSE_TICKS = 100;
    private static final int MAX_PLANTS_PER_PULSE = 3;
    private static final int MAX_FARMLAND_PER_PULSE = 3;
    private static final int LIQUID_COST_PER_PULSE = 30;
    private static final int NORMAL_POWDER_CHARGES = 12;
    private static final int HIGH_PURITY_POWDER_CHARGES = 48;
    private static final int[] INSERT_SLOTS = new int[]{SLOT_POWDER};
    private static final int[] EMPTY_SLOTS = new int[0];

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int charges;
    private int status = STATUS_IDLE;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> PULSE_TICKS;
                case DATA_CHARGES -> charges;
                case DATA_STATUS -> status;
                case DATA_LIQUID_COST -> LIQUID_COST_PER_PULSE;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_PROGRESS -> progress = value;
                case DATA_CHARGES -> charges = value;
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

    public SpiritFarmlandInfuserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_FARMLAND_INFUSER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritFarmlandInfuserBlockEntity infuser) {
        if (level.isClientSide()) {
            return;
        }
        if (infuser.tickInfusion()) {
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

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropContents(level, pos, this);
    }

    private boolean tickInfusion() {
        int oldProgress = progress;
        int oldCharges = charges;
        int oldStatus = status;

        if (charges <= 0 && !loadPowder()) {
            progress = 0;
            status = STATUS_NEED_POWDER;
            return changed(oldProgress, oldCharges, oldStatus);
        }

        if (!(level instanceof ServerLevel serverLevel) || !ModDimensions.isRPGHub(serverLevel)) {
            progress = 0;
            status = STATUS_NEED_LIQUID;
            return changed(oldProgress, oldCharges, oldStatus);
        }
        HubSpiritPoolSavedData poolData = HubSpiritPoolSavedData.get(serverLevel);

        if (!hasTarget()) {
            progress = 0;
            status = STATUS_NO_TARGET;
            return changed(oldProgress, oldCharges, oldStatus);
        }

        if (poolData.liquid() < LIQUID_COST_PER_PULSE) {
            progress = 0;
            status = STATUS_NEED_LIQUID;
            return changed(oldProgress, oldCharges, oldStatus);
        }

        status = STATUS_INFUSING;
        if (!HubRaidManager.canAdvanceSpiritPoweredWork(level, worldPosition)) {
            return changed(oldProgress, oldCharges, oldStatus);
        }
        progress++;
        if (progress % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                    4, 0.24D, 0.16D, 0.24D, 0.02D);
        }

        if (progress >= PULSE_TICKS) {
            int infused = infuseNearbyFarmland(serverLevel);
            int grown = growNearbyHerbs(serverLevel);
            progress = 0;
            if (infused + grown > 0) {
                if (!poolData.consumeLiquid(serverLevel, LIQUID_COST_PER_PULSE)) {
                    status = STATUS_NEED_LIQUID;
                    return changed(oldProgress, oldCharges, oldStatus);
                }
                charges--;
                serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.45F, 1.45F);
                serverLevel.sendParticles(ParticleTypes.GLOW,
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 1.05D, worldPosition.getZ() + 0.5D,
                        Math.min(16, (infused + grown) * 4), 0.32D, 0.18D, 0.32D, 0.02D);
            } else {
                status = STATUS_NO_TARGET;
            }
        }
        return changed(oldProgress, oldCharges, oldStatus);
    }

    private boolean changed(int oldProgress, int oldCharges, int oldStatus) {
        return oldProgress != progress || oldCharges != charges || oldStatus != status;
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

    private boolean hasTarget() {
        if (level == null) {
            return false;
        }
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dy = -Y_RANGE; dy <= Y_RANGE; dy++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    if (isGrowableHerb(worldPosition.offset(dx, dy, dz))) {
                        return true;
                    }
                    if (isConvertibleFarmland(worldPosition.offset(dx, dy, dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private int infuseNearbyFarmland(ServerLevel serverLevel) {
        List<BlockPos> targets = new ArrayList<>();
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dy = -Y_RANGE; dy <= Y_RANGE; dy++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    BlockPos target = worldPosition.offset(dx, dy, dz);
                    if (isConvertibleFarmland(target)) {
                        targets.add(target);
                    }
                }
            }
        }
        int infused = 0;
        while (!targets.isEmpty() && infused < MAX_FARMLAND_PER_PULSE) {
            int index = serverLevel.getRandom().nextInt(targets.size());
            BlockPos target = targets.remove(index);
            if (SpiritFarmlandManager.convertFarmland(serverLevel, target, true)) {
                infused++;
            }
        }
        return infused;
    }

    private int growNearbyHerbs(ServerLevel serverLevel) {
        List<BlockPos> targets = new ArrayList<>();
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dy = -Y_RANGE; dy <= Y_RANGE; dy++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    BlockPos target = worldPosition.offset(dx, dy, dz);
                    if (isGrowableHerb(target)) {
                        targets.add(target);
                    }
                }
            }
        }
        int grown = 0;
        while (!targets.isEmpty() && grown < MAX_PLANTS_PER_PULSE) {
            int index = serverLevel.getRandom().nextInt(targets.size());
            BlockPos target = targets.remove(index);
            BlockState state = serverLevel.getBlockState(target);
            if (!(state.getBlock() instanceof HerbCropBlock herb) || herb.isMaxAge(state)) {
                continue;
            }
            serverLevel.setBlock(target, herb.getStateForAge(herb.getAge(state) + 1), 2);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    target.getX() + 0.5D, target.getY() + 0.7D, target.getZ() + 0.5D,
                    3, 0.18D, 0.16D, 0.18D, 0.01D);
            grown++;
        }
        return grown;
    }

    private boolean isGrowableHerb(BlockPos pos) {
        if (level == null) {
            return false;
        }
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof HerbCropBlock herb) || herb.isMaxAge(state)) {
            return false;
        }
        return level.getBlockState(pos.below()).is(ModBlocks.SPIRIT_FARMLAND.get());
    }

    private boolean isConvertibleFarmland(BlockPos pos) {
        if (level == null || !level.hasChunkAt(pos)) {
            return false;
        }
        return level.getBlockState(pos).is(Blocks.FARMLAND);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_farmland_infuser");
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
        return new SpiritFarmlandInfuserMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("Progress", 0);
        charges = input.getIntOr("Charges", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Progress", progress);
        output.putInt("Charges", charges);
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
