package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.machine.WorkshopEnergy;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.machine.SpiritMachineFluidTank;
import com.yichede.yichederrpg.machine.FluidSideMode;
import com.yichede.yichederrpg.machine.SidedFluidHandler;
import com.yichede.yichederrpg.menu.SpiritStoneLiquefierMenu;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritStoneLiquefierBlockEntity extends com.yichede.yichederrpg.machine.SpiritMachineBlockEntity implements WorldlyContainer {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_COUNT = 1;
    public static final int CAPACITY = 250_000;
    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_AMOUNT = 3;
    public static final int DATA_CAPACITY = 4;
    public static final int DATA_SIDE_START = 5;
    public static final int DATA_COUNT = DATA_SIDE_START + 6;
    public static final int STATUS_IDLE = 0;
    public static final int STATUS_WORKING = 1;
    public static final int STATUS_NO_STONE = 2;
    public static final int STATUS_TANK_FULL = 3;
    private static final int PROCESS_TICKS = 100;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int status = STATUS_IDLE;
    private final SpiritMachineFluidTank fluid = new SpiritMachineFluidTank(1, CAPACITY,
            (slot, value) -> value == ModFluids.SPIRIT_LIQUID.get(), this::setChanged);
    private final FluidSideMode[] sideModes = new FluidSideMode[6];
    private final ResourceHandler<FluidResource>[] sidedHandlers = createSidedHandlers();
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return switch (index) {
            case DATA_PROGRESS -> progress;
            case DATA_TOTAL -> PROCESS_TICKS;
            case DATA_STATUS -> status;
            case DATA_AMOUNT -> fluid.amount(0);
            case DATA_CAPACITY -> CAPACITY;
            default -> index >= DATA_SIDE_START && index < DATA_COUNT
                    ? sideModes[index - DATA_SIDE_START].ordinal() : 0;
        }; }
        @Override public void set(int index, int value) {
            if (index == DATA_PROGRESS) progress = value;
            if (index == DATA_STATUS) status = value;
            if (index >= DATA_SIDE_START && index < DATA_COUNT) {
                sideModes[index - DATA_SIDE_START] = FluidSideMode.byId(value, FluidSideMode.OUTPUT);
            }
        }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public SpiritStoneLiquefierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_STONE_LIQUEFIER.get(), pos, state);
        java.util.Arrays.fill(sideModes, FluidSideMode.OUTPUT);
    }

    @Override public String machineModelId(){return "spirit_stone_liquefier";}

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritStoneLiquefierBlockEntity machine) {
        if (level.isClientSide()) return;
        machine.beginVisualTick();
        if (machine.tickMachine()) setChanged(level, pos, state);
        machine.finishVisualTick();
    }

    public SpiritMachineFluidTank fluidHandler() { return fluid; }
    public ResourceHandler<FluidResource> fluidHandler(@Nullable Direction side) {
        return side == null ? fluid : sidedHandlers[side.ordinal()];
    }
    public FluidSideMode sideMode(Direction side) { return sideModes[side.ordinal()]; }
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
            handlers[side.ordinal()] = new SidedFluidHandler(fluid, () -> sideModes[side.ordinal()]);
        }
        return handlers;
    }
    public ContainerData dataAccess() { return data; }

    private boolean tickMachine() {
        var energy = WorkshopEnergy.current().orElse(null);
        if (energy == null) return false;
        int oldProgress = progress;
        int oldStatus = status;
        int oldAmount = fluid.amount(0);
        ItemStack input = items.get(SLOT_INPUT);
        int value = SpiritStoneItem.liquidValue(input);
        if (value <= 0) {
            progress = 0;
            status = STATUS_NO_STONE;
            return oldProgress != progress || oldStatus != status;
        }
        if (fluid.amount(0) + value > CAPACITY) {
            progress = 0;
            status = STATUS_TANK_FULL;
            return oldProgress != progress || oldStatus != status;
        }
        status = STATUS_WORKING;
        if (!energy.canAdvance(level, worldPosition)) return oldStatus != status;
        recordWork();
        progress++;
        if (progress >= PROCESS_TICKS) {
            input.shrink(1);
            fluid.setAmount(0, ModFluids.SPIRIT_LIQUID.get(), fluid.amount(0) + value);
            progress = 0;
        }
        return oldProgress != progress || oldStatus != status || oldAmount != fluid.amount(0);
    }

    @Override protected Component getDefaultName() { return Component.translatable("block.yichederrpg.spirit_stone_liquefier"); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> items) { this.items = items; }
    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return new SpiritStoneLiquefierMenu(id, inventory, this, data); }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getIntOr("Progress", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
        fluid.deserialize(input.childOrEmpty("Fluid"));
        for (Direction side : Direction.values()) {
            sideModes[side.ordinal()] = FluidSideMode.byId(
                    input.getIntOr("FluidSide" + side.getName(), FluidSideMode.OUTPUT.ordinal()), FluidSideMode.OUTPUT);
        }
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Progress", progress);
        output.putInt("Status", status);
        fluid.serialize(output.child("Fluid"));
        for (Direction side : Direction.values()) {
            output.putInt("FluidSide" + side.getName(), sideMode(side).ordinal());
        }
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == SLOT_INPUT && SpiritStoneItem.liquidValue(stack) > 0; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_INPUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) { return false; }
}
