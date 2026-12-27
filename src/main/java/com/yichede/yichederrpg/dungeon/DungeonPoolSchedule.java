package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.registry.ModTerrainTickets;

/** Server-thread state shared by the nine pools. No world, player or chunk references. */
final class DungeonPoolSchedule {
    static final long FAST = 22_000_000L;
    static final long PAUSE = 35_000_000L;
    private static final int SLOW_LOAD_TICKS = 8;
    static final int SHARE = 10;
    private int credit;
    private boolean blocked;
    private int slowUntil;
    private boolean slow;

    // Tick averages omit disk/worker queue latency. A sustained wait counts as load
    // even when the main thread looks idle. One ticket lifetime prevents oscillation.
    void observeWait(int tick, int age) {
        if (age >= SLOW_LOAD_TICKS) {
            slow = true;
            slowUntil = tick + ModTerrainTickets.PRELOAD_TICKS;
        }
    }

    boolean congested(int tick) {
        if (slow && tick - slowUntil >= 0) slow = false;
        return slow;
    }

    void reset() {
        clear();
        slow = false;
    }

    static boolean allowed(boolean queued, long nanos) {
        return nanos <= (queued ? FAST : PAUSE);
    }

    static int priority(int ready, int base) {
        return ready == 0 ? 0 : ready < base ? 1 : 2;
    }

    // Accrue tenths of open starts, not elapsed ticks: a saturated chunk queue earns
    // nothing. A waiting pool may borrow one start before the foreground only when due.
    boolean beforeEntry(TerrainTickBudget work, int inFlight, int maxInFlight) {
        int free = work.availableStarts(inFlight, maxInFlight);
        // Carry the fractional remainder across a denied turn. Never bank two launches.
        credit = Math.min(2 * SHARE - 1, credit + free);
        boolean due = credit >= SHARE && free > 0;
        return due && blocked;
    }

    void begin(TerrainTickBudget work) {
        work.beginPoolShare(credit >= SHARE);
    }

    void finish(TerrainTickBudget work) {
        if (work.poolStarts() != 0) credit -= SHARE;
        blocked = work.poolBlocked();
        work.endPoolShare();
    }

    void clear() {
        credit = 0;
        blocked = false;
    }
}
