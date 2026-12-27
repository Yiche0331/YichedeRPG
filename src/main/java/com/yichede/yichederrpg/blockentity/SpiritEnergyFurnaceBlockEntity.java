package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.menu.SpiritEnergyFurnaceMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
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
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritEnergyFurnaceBlockEntity extends com.yichede.yichederrpg.machine.SpiritMachineBlockEntity implements WorldlyContainer {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_COUNT = 3;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_FUEL = 3;
    public static final int DATA_MAX_FUEL = 4;
    public static final int DATA_COUNT = 5;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_SMELTING = 1;
    public static final int STATUS_MISSING_INPUT = 2;
    public static final int STATUS_NO_RECIPE = 3;
    public static final int STATUS_OUTPUT_FULL = 4;
    public static final int STATUS_MISSING_FUEL = 5;

    private static final int MIN_SMELT_TICKS = 40;
    private static final int SMELT_SPEED_DIVISOR = 2;
    private static final int SHARED_FUEL_REQUEST_TICKS = 200;
    private static final int[] INSERT_SLOTS = new int[]{SLOT_INPUT, SLOT_FUEL};
    private static final int[] OUTPUT_SLOTS = new int[]{SLOT_OUTPUT};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int status = STATUS_IDLE;
    private int fuelTicks;
    private int maxFuelTicks;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> currentRecipe().map(recipe -> smeltTicks(recipe.value())).orElse(0);
                case DATA_STATUS -> status;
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

    public SpiritEnergyFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_ENERGY_FURNACE.get(), pos, state);
    }

    @Override public String machineModelId(){return "spirit_energy_furnace";}

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritEnergyFurnaceBlockEntity furnace) {
        if (level.isClientSide()) return;
        furnace.beginVisualTick();
        if (furnace.tickSmelting()) {
            setChanged(level, pos, state);
        }
        furnace.finishVisualTick();
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public static boolean isFuel(ItemStack stack) {
        return SpiritStoneItem.fuelTicks(stack) > 0;
    }

    private Optional<RecipeHolder<SmeltingRecipe>> currentRecipe() {
        if (!(level instanceof ServerLevel serverLevel) || items.get(SLOT_INPUT).isEmpty()) {
            return Optional.empty();
        }
        return serverLevel.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(items.get(SLOT_INPUT)), serverLevel);
    }

    private boolean tickSmelting() {
        int oldProgress = progress;
        int oldStatus = status;
        int oldFuelTicks = fuelTicks;
        int oldMaxFuelTicks = maxFuelTicks;

        ItemStack input = items.get(SLOT_INPUT);
        if (input.isEmpty()) {
            resetProgress(STATUS_MISSING_INPUT);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks);
        }

        Optional<RecipeHolder<SmeltingRecipe>> recipe = currentRecipe();
        if (recipe.isEmpty()) {
            resetProgress(STATUS_NO_RECIPE);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks);
        }

        ItemStack result = recipe.get().value().assemble(new SingleRecipeInput(input));
        if (result.isEmpty()) {
            resetProgress(STATUS_NO_RECIPE);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks);
        }
        if (!canOutput(result)) {
            resetProgress(STATUS_OUTPUT_FULL);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks);
        }
        if (!ensureFuel()) {
            resetProgress(STATUS_MISSING_FUEL);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks);
        }

        status = STATUS_SMELTING;
        if (!HubRaidManager.canAdvanceSpiritPoweredWork(level, worldPosition)) {
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks);
        }
        recordWork();
        progress++;
        consumeFuelTick();
        if (level instanceof ServerLevel serverLevel && progress % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.82D, worldPosition.getZ() + 0.5D,
                    4, 0.18D, 0.10D, 0.18D, 0.01D);
        }

        int totalTicks = smeltTicks(recipe.get().value());
        if (progress >= totalTicks) {
            addOutput(result);
            input.shrink(1);
            progress = 0;
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, worldPosition, SoundEvents.BLASTFURNACE_FIRE_CRACKLE,
                        SoundSource.BLOCKS, 0.55F, 1.35F);
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 0.95D, worldPosition.getZ() + 0.5D,
                        6, 0.22D, 0.12D, 0.22D, 0.02D);
            }
        }

        return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks);
    }

    private void resetProgress(int newStatus) {
        progress = 0;
        status = newStatus;
    }

    private boolean changed(int oldProgress, int oldStatus, int oldFuelTicks, int oldMaxFuelTicks) {
        return oldProgress != progress
                || oldStatus != status
                || oldFuelTicks != fuelTicks
                || oldMaxFuelTicks != maxFuelTicks;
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

    private boolean canOutput(ItemStack result) {
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(output, result)) {
            return false;
        }
        int maxStackSize = Math.min(getMaxStackSize(), result.getMaxStackSize());
        return output.getCount() + result.getCount() <= maxStackSize;
    }

    private void addOutput(ItemStack result) {
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            items.set(SLOT_OUTPUT, result.copy());
        } else {
            output.grow(result.getCount());
        }
    }

    private static int smeltTicks(SmeltingRecipe recipe) {
        return Math.max(MIN_SMELT_TICKS, recipe.cookingTime() / SMELT_SPEED_DIVISOR);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_energy_furnace");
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
        return new SpiritEnergyFurnaceMenu(id, inventory, this, dataAccess);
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
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Progress", progress);
        output.putInt("Status", status);
        output.putInt("FuelTicks", fuelTicks);
        output.putInt("MaxFuelTicks", maxFuelTicks);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack oldStack = items.get(slot);
        boolean same = !stack.isEmpty() && ItemStack.isSameItemSameComponents(oldStack, stack);
        super.setItem(slot, stack);
        if (slot == SLOT_INPUT && !same) {
            progress = 0;
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_FUEL) {
            return isFuel(stack);
        }
        return slot == SLOT_INPUT;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INSERT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return slot != SLOT_OUTPUT && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == SLOT_OUTPUT;
    }




}
