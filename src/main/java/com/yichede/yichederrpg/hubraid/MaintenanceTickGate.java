package com.yichede.yichederrpg.hubraid;

/** Per-level tick gate: immediate first check, bounded retries, safe on clock rewind. */
public final class MaintenanceTickGate {
    private boolean initialized;
    private long lastTick;

    public boolean due(long now, int interval) {
        if (interval < 1) throw new IllegalArgumentException("interval must be positive");
        if (!initialized || now < lastTick || now - lastTick >= interval) {
            initialized = true;
            lastTick = now;
            return true;
        }
        return false;
    }
}
