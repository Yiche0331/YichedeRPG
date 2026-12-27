package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.machine.WorkshopEnergy;
import com.yichede.yichederrpg.machine.SpiritMachineFluidTank;
import com.yichede.yichederrpg.machine.FluidSideMode;
import com.yichede.yichederrpg.machine.SidedFluidHandler;
import com.yichede.yichederrpg.machine.SpiritOreWashingRecipes;
import com.yichede.yichederrpg.menu.SpiritOreWasherMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritOreWasherBlockEntity extends com.yichede.yichederrpg.machine.SpiritMachineBlockEntity implements WorldlyContainer {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 4;
    public static final int OUTPUT_START = 4;
    public static final int OUTPUT_COUNT = 9;
    public static final int SLOT_WATER_BUCKET = 13;
    public static final int SLOT_EMPTY_BUCKET = 14;
    public static final int SLOT_COUNT = 15;
    public static final int TANK_CAPACITY = 16_000;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_MODE = 3;
    public static final int DATA_WATER = 4;
    public static final int DATA_SPIRIT = 5;
    public static final int DATA_ACTIVE_SLOT = 6;
    public static final int DATA_CAPACITY = 7;
    public static final int DATA_SIDE_START = 8;
    public static final int DATA_COUNT = DATA_SIDE_START + 6;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_WORKING = 1;
    public static final int STATUS_NO_ORE = 2;
    public static final int STATUS_NO_FLUID = 3;
    public static final int STATUS_OUTPUT_FULL = 4;
    public static final int STATUS_UNSUPPORTED_MODE = 5;

    private static final int[] INPUT_SLOTS = {0, 1, 2, 3, SLOT_WATER_BUCKET};
    private static final int[] OUTPUT_SLOTS = {4, 5, 6, 7, 8, 9, 10, 11, 12, SLOT_EMPTY_BUCKET};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int status = STATUS_IDLE;
    private int mode = SpiritOreWashingRecipes.MODE_WATER;
    private int nextInputSlot;
    private int activeInputSlot = -1;
    private Item activeInputItem = Items.AIR;
    private final com.yichede.yichederrpg.machine.PendingMachineBatch<ItemStack> pendingBatch = new com.yichede.yichederrpg.machine.PendingMachineBatch<>();
    private final SpiritMachineFluidTank fluids = new SpiritMachineFluidTank(2, TANK_CAPACITY,
            (slot, fluid) -> slot == 0 ? fluid == Fluids.WATER : fluid == ModFluids.SPIRIT_LIQUID.get(), this::setChanged);
    private final FluidSideMode[] sideModes = new FluidSideMode[6];
    private final ResourceHandler<FluidResource>[] sidedHandlers = createSidedHandlers();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> activeRecipe().map(recipe -> recipe.ticks(mode)).orElse(0);
                case DATA_STATUS -> status;
                case DATA_MODE -> mode;
                case DATA_WATER -> fluids.amount(0);
                case DATA_SPIRIT -> fluids.amount(1);
                case DATA_ACTIVE_SLOT -> activeInputSlot;
                case DATA_CAPACITY -> TANK_CAPACITY;
                default -> index >= DATA_SIDE_START && index < DATA_COUNT
                        ? sideModes[index - DATA_SIDE_START].ordinal() : 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == DATA_PROGRESS) progress = value;
            if (index == DATA_STATUS) status = value;
            if (index == DATA_MODE) mode = value;
            if (index == DATA_ACTIVE_SLOT) activeInputSlot = value;
            if (index >= DATA_SIDE_START && index < DATA_COUNT) {
                sideModes[index - DATA_SIDE_START] = FluidSideMode.byId(value, FluidSideMode.INPUT);
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SpiritOreWasherBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_ORE_WASHER.get(), pos, state);
        java.util.Arrays.fill(sideModes, FluidSideMode.INPUT);
    }

    @Override public String machineModelId(){return "spirit_ore_washer";}

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritOreWasherBlockEntity washer) {
        if (level.isClientSide()) return;
        washer.beginVisualTick();
        if (washer.tickMachine()) setChanged(level, pos, state);
        washer.finishVisualTick();
    }

    public SpiritMachineFluidTank fluidHandler() {
        return fluids;
    }

    public ResourceHandler<FluidResource> fluidHandler(@Nullable Direction side) {
        return side == null ? fluids : sidedHandlers[side.ordinal()];
    }

    public FluidSideMode sideMode(Direction side) {
        return sideModes[side.ordinal()];
    }

    public boolean cycleSideMode(Direction side, boolean reverse) {
        FluidSideMode current = sideMode(side);
        sideModes[side.ordinal()] = reverse ? current.previous() : current.next();
        setChanged();
        return true;
    }

    public boolean cycleSideMode(int sideId) {
        if (sideId < 0 || sideId >= sideModes.length) return false;
        return cycleSideMode(Direction.from3DDataValue(sideId), false);
    }

    @SuppressWarnings("unchecked")
    private ResourceHandler<FluidResource>[] createSidedHandlers() {
        ResourceHandler<FluidResource>[] handlers = new ResourceHandler[6];
        for (Direction side : Direction.values()) {
            handlers[side.ordinal()] = new SidedFluidHandler(fluids, () -> sideModes[side.ordinal()]);
        }
        return handlers;
    }

    public ContainerData dataAccess() {
        return data;
    }

    public boolean setMode(int mode) {
        if (mode < SpiritOreWashingRecipes.MODE_WATER || mode > SpiritOreWashingRecipes.MODE_SPIRIT_PURITY) return false;
        if (this.mode != mode) {
            this.mode = mode;
            progress = 0;
            activeInputSlot = -1;
            activeInputItem = Items.AIR;
            setChanged();
        }
        return true;
    }

    private boolean tickMachine() {
        var energy = WorkshopEnergy.current().orElse(null);
        if (energy == null) return false;
        int oldProgress = progress;
        int oldStatus = status;
        int oldWater = fluids.amount(0);
        int oldSpirit = fluids.amount(1);
        fillWaterFromBucket();

        if (!pendingBatch.isEmpty()) {
            if (pendingBatch.tryFlush(this::insertPendingBatch)) {
                status = STATUS_IDLE;
                return true;
            }
            status = STATUS_OUTPUT_FULL;
            return changed(oldProgress, oldStatus, oldWater, oldSpirit);
        }

        if (activeInputSlot < INPUT_START || activeInputSlot >= INPUT_START + INPUT_COUNT
                || SpiritOreWashingRecipes.find(items.get(activeInputSlot)).isEmpty()
                || items.get(activeInputSlot).getItem() != activeInputItem) {
            activeInputSlot = findNextInput();
            activeInputItem = activeInputSlot < 0 ? Items.AIR : items.get(activeInputSlot).getItem();
            progress = 0;
        }
        Optional<SpiritOreWashingRecipes.Recipe> recipe = activeRecipe();
        if (recipe.isEmpty()) {
            status = STATUS_NO_ORE;
            return changed(oldProgress, oldStatus, oldWater, oldSpirit);
        }
        if (!recipe.get().supportsMode(mode)) {
            status = STATUS_UNSUPPORTED_MODE;
            progress = 0;
            return changed(oldProgress, oldStatus, oldWater, oldSpirit);
        }
        int cost = recipe.get().fluidCost(mode);
        int tankSlot = mode == SpiritOreWashingRecipes.MODE_WATER ? 0 : 1;
        if (fluids.amount(tankSlot) < cost) {
            status = STATUS_NO_FLUID;
            return changed(oldProgress, oldStatus, oldWater, oldSpirit);
        }
        status = STATUS_WORKING;
        if (!energy.canAdvance(level, worldPosition)) {
            return changed(oldProgress, oldStatus, oldWater, oldSpirit);
        }
        recordWork();
        progress++;
        if (progress < recipe.get().ticks(mode)) return true;

        List<ItemStack> rolled = recipe.get().roll(level.getRandom(), mode);
        // Pay exactly once and persist the completed batch even if no output slot is free.
        pendingBatch.complete(rolled);
        items.get(activeInputSlot).shrink(1);
        fluids.setAmount(tankSlot, tankSlot == 0 ? Fluids.WATER : ModFluids.SPIRIT_LIQUID.get(), fluids.amount(tankSlot) - cost);
        nextInputSlot = (activeInputSlot + 1) % INPUT_COUNT;
        activeInputSlot = -1;
        activeInputItem = Items.AIR;
        progress = 0;
        status = pendingBatch.tryFlush(this::insertPendingBatch) ? STATUS_IDLE : STATUS_OUTPUT_FULL;
        return true;
    }

    private boolean insertPendingBatch(List<ItemStack> batch) {
        if (!canInsertAll(batch)) return false;
        insertAll(batch);
        return true;
    }

    public void dropPendingBatch(Level level, BlockPos pos) {
        for (ItemStack stack : pendingBatch.drain())
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        setChanged();
    }

    private void fillWaterFromBucket() {
        ItemStack bucket = items.get(SLOT_WATER_BUCKET);
        if (!bucket.is(Items.WATER_BUCKET) || fluids.amount(0) > TANK_CAPACITY - 1000) return;
        ItemStack empty = items.get(SLOT_EMPTY_BUCKET);
        if (!empty.isEmpty() && (!empty.is(Items.BUCKET) || empty.getCount() >= empty.getMaxStackSize())) return;
        bucket.shrink(1);
        if (empty.isEmpty()) items.set(SLOT_EMPTY_BUCKET, new ItemStack(Items.BUCKET));
        else empty.grow(1);
        fluids.setAmount(0, Fluids.WATER, fluids.amount(0) + 1000);
    }

    private int findNextInput() {
        for (int offset = 0; offset < INPUT_COUNT; offset++) {
            int slot = (nextInputSlot + offset) % INPUT_COUNT;
            if (SpiritOreWashingRecipes.find(items.get(slot)).isPresent()) return slot;
        }
        return -1;
    }

    private Optional<SpiritOreWashingRecipes.Recipe> activeRecipe() {
        return activeInputSlot < 0 ? Optional.empty() : SpiritOreWashingRecipes.find(items.get(activeInputSlot));
    }

    private boolean canInsertAll(List<ItemStack> additions) {
        NonNullList<ItemStack> test = NonNullList.withSize(OUTPUT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < OUTPUT_COUNT; i++) test.set(i, items.get(OUTPUT_START + i).copy());
        for (ItemStack addition : additions) if (!merge(test, addition.copy())) return false;
        return true;
    }

    private void insertAll(List<ItemStack> additions) {
        NonNullList<ItemStack> output = NonNullList.withSize(OUTPUT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < OUTPUT_COUNT; i++) output.set(i, items.get(OUTPUT_START + i));
        for (ItemStack addition : additions) merge(output, addition.copy());
        for (int i = 0; i < OUTPUT_COUNT; i++) items.set(OUTPUT_START + i, output.get(i));
    }

    private static boolean merge(NonNullList<ItemStack> slots, ItemStack incoming) {
        for (ItemStack stack : slots) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, incoming)) {
                int moved = Math.min(incoming.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                incoming.shrink(moved);
                if (incoming.isEmpty()) return true;
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).isEmpty()) {
                int moved = Math.min(incoming.getCount(), incoming.getMaxStackSize());
                ItemStack placed = incoming.copy();
                placed.setCount(moved);
                slots.set(i, placed);
                incoming.shrink(moved);
                if (incoming.isEmpty()) return true;
            }
        }
        return incoming.isEmpty();
    }

    private boolean changed(int oldProgress, int oldStatus, int oldWater, int oldSpirit) {
        return oldProgress != progress || oldStatus != status || oldWater != fluids.amount(0) || oldSpirit != fluids.amount(1);
    }

    @Override protected Component getDefaultName() { return Component.translatable("block.yichederrpg.spirit_ore_washer"); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return new SpiritOreWasherMenu(id, inventory, this, data); }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("Progress", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
        mode = Math.max(0, Math.min(2, input.getIntOr("Mode", SpiritOreWashingRecipes.MODE_WATER)));
        nextInputSlot = Math.floorMod(input.getIntOr("NextInput", 0), INPUT_COUNT);
        activeInputSlot = input.getIntOr("ActiveInput", -1);
        if (activeInputSlot < 0 || activeInputSlot >= INPUT_COUNT) activeInputSlot = -1;
        activeInputItem = activeInputSlot < 0 ? Items.AIR : items.get(activeInputSlot).getItem();
        pendingBatch.restore(input.read("CompletedBatch", ItemStack.CODEC.listOf()).orElse(List.of()));
        fluids.deserialize(input.childOrEmpty("Fluids"));
        for (Direction side : Direction.values()) {
            sideModes[side.ordinal()] = FluidSideMode.byId(
                    input.getIntOr("FluidSide" + side.getName(), FluidSideMode.INPUT.ordinal()), FluidSideMode.INPUT);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Progress", progress);
        output.putInt("Status", status);
        output.putInt("Mode", mode);
        output.putInt("NextInput", nextInputSlot);
        output.putInt("ActiveInput", activeInputSlot);
        output.store("CompletedBatch", ItemStack.CODEC.listOf(), pendingBatch.results());
        fluids.serialize(output.child("Fluids"));
        for (Direction side : Direction.values()) {
            output.putInt("FluidSide" + side.getName(), sideMode(side).ordinal());
        }
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT) return SpiritOreWashingRecipes.find(stack).isPresent();
        return slot == SLOT_WATER_BUCKET && stack.is(Items.WATER_BUCKET);
    }
    @Override public int[] getSlotsForFace(Direction side) { return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) { return slot >= OUTPUT_START && slot < OUTPUT_START + OUTPUT_COUNT || slot == SLOT_EMPTY_BUCKET; }
}
