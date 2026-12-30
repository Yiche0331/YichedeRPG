package com.yichede.yichederrpg.dungeon;

import java.util.concurrent.TimeUnit;

/** A monotonic gate: lag never stretches a five-second notice into a hundred slow ticks. */
final class DungeonEntryCountdown {
    static final int SECONDS = 5;
    private final long started;
    private int shown = SECONDS + 1;

    private DungeonEntryCountdown(long now) {
        started = now;
    }

    static DungeonEntryCountdown forRequest(boolean worldEvent, int members, long now) {
        return !worldEvent && members > 1 ? new DungeonEntryCountdown(now) : null;
    }

    int remaining(long now) {
        long elapsed = Math.max(0, now - started);
        return (int) Math.max(0, SECONDS - TimeUnit.NANOSECONDS.toSeconds(elapsed));
    }

    /** A late tick skips past numbers, never sends stale messages in a burst. */
    int poll(long now) {
        int left = remaining(now);
        if (left >= shown) return -1;
        shown = left;
        return left;
    }
}
