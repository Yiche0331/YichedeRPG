package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.menu.SpiritStoneGrindingTableMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritStoneGrindingTableBlockEntity extends com.yichede.yichederrpg.machine.SpiritMachineBlockEntity implements WorldlyContainer {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_SPIRIT_POWDER = 1;
    public static final int SLOT_STONE_DUST = 2;
    public static final int SLOT_HIGH_PURITY_POWDER = 3;
    public static final int SLOT_FUEL = 4;
    public static final int SLOT_COUNT = 5;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_TIER = 3;
    public static final int DATA_FUEL = 4;
    public static final int DATA_MAX_FUEL = 5;
    public static final int DATA_COUNT = 6;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_GRINDING = 1;
    public static final int STATUS_MISSING_STONE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_MISSING_FUEL = 4;

    private static final int[] INSERT_SLOTS = new int[]{SLOT_INPUT, SLOT_FUEL};
    private static final int[] OUTPUT_SLOTS = new int[]{SLOT_SPIRIT_POWDER, SLOT_STONE_DUST, SLOT_HIGH_PURITY_POWDER};
    private static final int SHARED_FUEL_REQUEST_TICKS = 200;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int status = STATUS_IDLE;
    private int fuelTicks;
    private int maxFuelTicks;
    private SpiritVeinTier currentTier = SpiritVeinTier.LOW;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> currentRecipe() == null ? 0 : currentRecipe().ticks();
                case DATA_STATUS -> status;
                case DATA_TIER -> currentTier.ordinal();
                case DATA_FUEL -> fuelTicks;
                case DATA_MAX_FUEL -> maxFuelTicks;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_PROGRESS -> progress = value;
                case DATA_STATUS -> status = value;
                case DATA_TIER -> currentTier = tierByOrdinal(value);
                case DATA_FUEL -> fuelTicks = value;
                case DATA_MAX_FUEL -> maxFuelTicks = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SpiritStoneGrindingTableBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SPIRIT_STONE_GRINDING_TABLE.get(), pos, blockState);
    }

    @Override public String machineModelId(){return "spirit_stone_grinding_table";}

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritStoneGrindingTableBlockEntity table) {
        if (level.isClientSide()) return;
        table.beginVisualTick();
        if (table.tickGrinding()) {
            setChanged(level, pos, state);
        }
        table.finishVisualTick();
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public static boolean isGrindableSpiritStone(ItemStack stack) {
        return GrindingRecipe.forInput(stack) != null;
    }

    public static boolean isFuel(ItemStack stack) {
        return SpiritStoneItem.fuelTicks(stack) > 0;
    }

    @Nullable
    private GrindingRecipe currentRecipe() {
        return GrindingRecipe.forInput(items.get(SLOT_INPUT));
    }

    private boolean tickGrinding() {
        int oldProgress = progress;
        int oldStatus = status;
        int oldFuelTicks = fuelTicks;
        int oldMaxFuelTicks = maxFuelTicks;
        SpiritVeinTier oldTier = currentTier;

        GrindingRecipe recipe = currentRecipe();
        if (recipe == null) {
            resetProgress(STATUS_MISSING_STONE);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldTier);
        }
        currentTier = recipe.tier();
        if (!canOutput(recipe)) {
            resetProgress(STATUS_OUTPUT_FULL);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldTier);
        }
        if (!ensureFuel()) {
            resetProgress(STATUS_MISSING_FUEL);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldTier);
        }

        status = STATUS_GRINDING;
        if (!HubRaidManager.canAdvanceSpiritPoweredWork(level, worldPosition)) {
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldTier);
        }
        recordWork();
        progress++;
        consumeFuelTick();
        if (level instanceof ServerLevel serverLevel && progress % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.9D, worldPosition.getZ() + 0.5D,
                    6, 0.28D, 0.12D, 0.28D, 0.01D);
        }

        if (progress >= recipe.ticks()) {
            ItemStack input = items.get(SLOT_INPUT);
            input.shrink(1);
            addOutput(SLOT_SPIRIT_POWDER, recipe.primaryOutput(), recipe.primaryCount());
            addOutput(SLOT_STONE_DUST, ModItems.STONE_DUST.get(), recipe.stoneDust());
            int pureCount = recipe.highPurityPowder();
            if (recipe.highPurityChance() > 0.0D && level != null && level.getRandom().nextDouble() < recipe.highPurityChance()) {
                pureCount += 1;
            }
            addOutput(SLOT_HIGH_PURITY_POWDER, ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get(), pureCount);
            progress = 0;
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.65F, 0.85F);
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                        8, 0.25D, 0.12D, 0.25D, 0.02D);
            }
        }
        return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldTier);
    }

    private void resetProgress(int newStatus) {
        progress = 0;
        status = newStatus;
    }

    private boolean changed(int oldProgress, int oldStatus, int oldFuelTicks, int oldMaxFuelTicks, SpiritVeinTier oldTier) {
        return oldProgress != progress
                || oldStatus != status
                || oldFuelTicks != fuelTicks
                || oldMaxFuelTicks != maxFuelTicks
                || oldTier != currentTier;
    }

    private boolean ensureFuel() {
        if (fuelTicks > 0) {
            return true;
        }
        ItemStack fuel = items.get(SLOT_FUEL);
        int burnTicks = SpiritStoneItem.fuelTicks(fuel);
        if (burnTicks > 0) {
            fuel.shrink(1);
            fuelTicks = burnTicks;
            maxFuelTicks = burnTicks;
            return true;
        }
        if (level != null) {
            int sharedFuel = HubSpiritPoolSavedData.extractFuel(level, SHARED_FUEL_REQUEST_TICKS);
            if (sharedFuel > 0) {
                fuelTicks = sharedFuel;
                maxFuelTicks = sharedFuel;
                return true;
            }
        }
        maxFuelTicks = 0;
        return false;
    }

    private void consumeFuelTick() {
        if (fuelTicks > 0) {
            fuelTicks--;
        }
        if (fuelTicks <= 0 && items.get(SLOT_FUEL).isEmpty()) {
            maxFuelTicks = 0;
        }
    }

    private boolean canOutput(GrindingRecipe recipe) {
        return canOutput(SLOT_SPIRIT_POWDER, recipe.primaryOutput(), recipe.primaryCount())
                && canOutput(SLOT_STONE_DUST, ModItems.STONE_DUST.get(), recipe.stoneDust())
                && canOutput(SLOT_HIGH_PURITY_POWDER, ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get(),
                recipe.highPurityPowder() + (recipe.highPurityChance() > 0.0D ? 1 : 0));
    }

    private boolean canOutput(int slot, Item item, int count) {
        if (count <= 0) {
            return true;
        }
        ItemStack output = items.get(slot);
        return output.isEmpty() || (output.is(item) && output.getCount() + count <= output.getMaxStackSize());
    }

    private void addOutput(int slot, Item item, int count) {
        if (count <= 0) {
            return;
        }
        ItemStack output = items.get(slot);
        if (output.isEmpty()) {
            items.set(slot, new ItemStack(item, count));
        } else {
            output.grow(count);
        }
    }

    private SpiritVeinTier tierByOrdinal(int ordinal) {
        SpiritVeinTier[] values = SpiritVeinTier.values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_stone_grinding_table");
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
        return new SpiritStoneGrindingTableMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("Progress", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
        fuelTicks = input.getIntOr("FuelTicks", 0);
        maxFuelTicks = input.getIntOr("MaxFuelTicks", 0);
        currentTier = tierByOrdinal(input.getIntOr("CurrentTier", SpiritVeinTier.LOW.ordinal()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Progress", progress);
        output.putInt("Status", status);
        output.putInt("FuelTicks", fuelTicks);
        output.putInt("MaxFuelTicks", maxFuelTicks);
        output.putInt("CurrentTier", currentTier.ordinal());
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_FUEL) {
            return isFuel(stack);
        }
        return slot == SLOT_INPUT && isGrindableSpiritStone(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INSERT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return (slot == SLOT_INPUT || slot == SLOT_FUEL) && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == SLOT_SPIRIT_POWDER || slot == SLOT_STONE_DUST || slot == SLOT_HIGH_PURITY_POWDER;
    }





    private record GrindingRecipe(
            SpiritVeinTier tier,
            int ticks,
            Item primaryOutput,
            int primaryCount,
            int stoneDust,
            int highPurityPowder,
            double highPurityChance
    ) {
        @Nullable
        private static GrindingRecipe forInput(ItemStack stack) {
            if (stack.isEmpty()) {
                return null;
            }
            SpiritVeinTier tier = SpiritStoneItem.tierOf(stack).orElse(null);
            if (tier != null) {
                return forTier(tier);
            }
            if (stack.is(Items.SULFUR)) {
                return mineral(ModItems.SULFUR_POWDER.get(), 4, 160);
            }
            if (stack.is(Items.SULFUR_SPIKE)) {
                return mineral(ModItems.SULFUR_POWDER.get(), 1, 60);
            }
            if (stack.is(Items.CINNABAR)) {
                return mineral(ModItems.CINNABAR_POWDER.get(), 4, 160);
            }
            return null;
        }

        private static GrindingRecipe mineral(Item output, int count, int ticks) {
            return new GrindingRecipe(SpiritVeinTier.LOW, ticks, output, count, 0, 0, 0.0D);
        }

        private static GrindingRecipe forTier(SpiritVeinTier tier) {
            return switch (tier) {
                case LOW -> new GrindingRecipe(tier, 200, ModItems.SPIRIT_STONE_POWDER.get(), 2, 4, 0, 0.0D);
                case MID -> new GrindingRecipe(tier, 320, ModItems.SPIRIT_STONE_POWDER.get(), 4, 3, 0, 0.0D);
                case HIGH -> new GrindingRecipe(tier, 520, ModItems.SPIRIT_STONE_POWDER.get(), 8, 2, 0, 0.05D);
                case PEAK -> new GrindingRecipe(tier, 840, ModItems.SPIRIT_STONE_POWDER.get(), 14, 1, 0, 0.20D);
                case HEAVENLY -> new GrindingRecipe(tier, 1400, ModItems.SPIRIT_STONE_POWDER.get(), 0, 0, 8, 0.0D);
            };
        }
    }
}
