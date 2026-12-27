package com.yichede.yichederrpg.machine;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.function.Supplier;

public final class SidedFluidHandler implements ResourceHandler<FluidResource> {
    private final ResourceHandler<FluidResource> delegate;
    private final Supplier<FluidSideMode> mode;

    public SidedFluidHandler(ResourceHandler<FluidResource> delegate, Supplier<FluidSideMode> mode) {
        this.delegate = delegate;
        this.mode = mode;
    }

    @Override public int size() { return delegate.size(); }
    @Override public FluidResource getResource(int slot) { return delegate.getResource(slot); }
    @Override public long getAmountAsLong(int slot) { return delegate.getAmountAsLong(slot); }
    @Override public long getCapacityAsLong(int slot, FluidResource resource) { return delegate.getCapacityAsLong(slot, resource); }
    @Override public boolean isValid(int slot, FluidResource resource) { return mode.get().allowsInsert() && delegate.isValid(slot, resource); }

    @Override
    public int insert(int slot, FluidResource resource, int amount, TransactionContext transaction) {
        return mode.get().allowsInsert() ? delegate.insert(slot, resource, amount, transaction) : 0;
    }

    @Override
    public int extract(int slot, FluidResource resource, int amount, TransactionContext transaction) {
        return mode.get().allowsExtract() ? delegate.extract(slot, resource, amount, transaction) : 0;
    }
}
