package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.machine.SpiritMachineFluidTank;
import com.yichede.yichederrpg.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

import javax.annotation.Nullable;

public final class WarshipFuelTankBlockEntity extends BlockEntity {
    public static final int CAPACITY = 500_000;

    private final SpiritMachineFluidTank tank = new SpiritMachineFluidTank(
            1, CAPACITY, (slot, fluid) -> fluid == ModFluids.SPIRIT_LIQUID.get(), this::setChanged);
    private BlockPos linkedCorePos;

    public WarshipFuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(WarshipContent.FUEL_TANK_BLOCK_ENTITY.get(), pos, state);
    }

    public ResourceHandler<FluidResource> localTank() {
        return tank;
    }

    public ResourceHandler<FluidResource> fluidHandler(@Nullable Direction side) {
        if (linkedCorePos != null && level != null
                && level.getBlockEntity(linkedCorePos) instanceof WarshipCoreBlockEntity core) {
            return core.fluidHandler();
        }
        return tank;
    }

    public int amount() {
        return tank.amount(0);
    }

    public void linkTo(BlockPos corePos) {
        linkedCorePos = corePos == null ? null : corePos.immutable();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tank.deserialize(input.childOrEmpty("Fluid"));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.serialize(output.child("Fluid"));
    }
}
