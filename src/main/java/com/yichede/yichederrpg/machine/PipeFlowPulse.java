package com.yichede.yichederrpg.machine;

import net.minecraft.world.level.material.Fluid;

/** A shared display lease. No world, graph, machine, or inventory references. */
public final class PipeFlowPulse {
    private static final int VISIBLE_TICKS = 24;
    private Fluid fluid;
    private long lastTransfer;

    public boolean refresh(Fluid next, long now) {
        boolean changed = fluid != next || !visible(now);
        fluid = next;
        lastTransfer = now;
        return changed;
    }

    public boolean visible(long now) {
        return fluid != null && now >= lastTransfer && now - lastTransfer < VISIBLE_TICKS;
    }
}
