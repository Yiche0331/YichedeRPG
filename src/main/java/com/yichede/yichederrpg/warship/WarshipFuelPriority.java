package com.yichede.yichederrpg.warship;

public enum WarshipFuelPriority {
    FLUID_FIRST,
    STONE_FIRST,
    FLUID_ONLY,
    STONE_ONLY;

    public WarshipFuelPriority next() {
        WarshipFuelPriority[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static WarshipFuelPriority byId(int id) {
        WarshipFuelPriority[] values = values();
        return id >= 0 && id < values.length ? values[id] : FLUID_FIRST;
    }
}
