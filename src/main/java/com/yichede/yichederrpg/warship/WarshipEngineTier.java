package com.yichede.yichederrpg.warship;

public enum WarshipEngineTier {
    LOW(4_096),
    MIDDLE(8_192),
    HIGH(16_384),
    PEAK(24_576),
    HEAVENLY(32_768);

    private final int thrust;

    WarshipEngineTier(int thrust) {
        this.thrust = thrust;
    }

    public int thrust() {
        return thrust;
    }
}
