package com.yichede.yichederrpg.machine;

import net.minecraft.network.chat.Component;

public enum FluidSideMode {
    AUTO(true, true, "auto"),
    INPUT(true, false, "input"),
    OUTPUT(false, true, "output"),
    CLOSED(false, false, "closed");

    private final boolean allowsInsert;
    private final boolean allowsExtract;
    private final String translationSuffix;

    FluidSideMode(boolean allowsInsert, boolean allowsExtract, String translationSuffix) {
        this.allowsInsert = allowsInsert;
        this.allowsExtract = allowsExtract;
        this.translationSuffix = translationSuffix;
    }

    public boolean allowsInsert() {
        return allowsInsert;
    }

    public boolean allowsExtract() {
        return allowsExtract;
    }

    public FluidSideMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public FluidSideMode previous() {
        return values()[(ordinal() + values().length - 1) % values().length];
    }

    public Component displayName() {
        return Component.translatable("fluid_side_mode.yichederrpg." + translationSuffix);
    }

    public static FluidSideMode byId(int id, FluidSideMode fallback) {
        return id >= 0 && id < values().length ? values()[id] : fallback;
    }
}
