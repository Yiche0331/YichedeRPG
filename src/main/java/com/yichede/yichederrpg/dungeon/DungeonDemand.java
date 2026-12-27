package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import java.util.EnumMap;
import java.util.concurrent.TimeUnit;

/** Server thread only. Two successful launches are enough to saturate the bonus for one type. */
final class DungeonDemand {
    static final long WINDOW = TimeUnit.MINUTES.toNanos(30);
    static final long IDLE_GRACE = TimeUnit.MINUTES.toNanos(10);
    private final EnumMap<DungeonType, Starts> starts = new EnumMap<>(DungeonType.class);
    private boolean empty;
    private long emptySince;

    private record Starts(long latest, long previous) {}

    void launched(DungeonType type, long now) {
        var old = starts.get(type);
        starts.put(type, new Starts(now, old == null ? now - WINDOW : old.latest));
    }

    int target(DungeonType type, boolean online, long now, int base, int cap) {
        int target = Math.min(base, cap);
        if (!online || target == cap) return target;
        var last = starts.get(type);
        if (last == null || now - last.latest >= WINDOW) return target;
        return Math.min(cap, target + (now - last.previous < WINDOW ? 2 : 1));
    }

    // Never hold a server awake indefinitely if even the first load fails to complete.
    boolean idleGrace(boolean online, long now) {
        if (online) {
            empty = false;
            return false;
        }
        if (!empty) {
            emptySince = now;
            empty = true;
        }
        return now - emptySince < IDLE_GRACE;
    }

    void clear() {
        starts.clear();
        empty = false;
    }
}
