package com.yichede.yichederrpg.machine;

import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

import java.util.function.BiPredicate;

public final class SpiritMachineFluidTank extends FluidStacksResourceHandler {
    private final BiPredicate<Integer, Fluid> validator;
    private final Runnable changed;

    public SpiritMachineFluidTank(int slots, int capacity, BiPredicate<Integer, Fluid> validator, Runnable changed) {
        super(slots, capacity);
        this.validator = validator;
        this.changed = changed;
    }

    @Override
    public boolean isValid(int slot, FluidResource resource) {
        return !resource.isEmpty() && validator.test(slot, resource.getFluid());
    }

    @Override
    protected void onContentsChanged(int slot, net.neoforged.neoforge.fluids.FluidStack stack) {
        changed.run();
    }

    public int amount(int slot) {
        return getAmountAsInt(slot);
    }

    public void setAmount(int slot, Fluid fluid, int amount) {
        set(slot, amount <= 0 ? FluidResource.EMPTY : FluidResource.of(fluid), Math.max(0, amount));
    }
}
