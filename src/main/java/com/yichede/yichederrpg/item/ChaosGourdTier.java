package com.yichede.yichederrpg.item;

public enum ChaosGourdTier {
    LOW(15_000),
    MID(60_000),
    HIGH(150_000),
    CHAOS(300_000);

    private final int capacity;

    ChaosGourdTier(int capacity) {
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }
}
