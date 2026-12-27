package com.yichede.yichederrpg.warship;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Gate survives a completed block: switching targets cannot buy another mining step this tick. */
public final class WarshipMiningTickGate {
    private final Map<UUID, Long> accepted = new HashMap<>();
    public boolean accept(UUID player, long tick) {
        Long previous = accepted.get(player);
        if (previous != null && previous == tick) return false;
        accepted.put(player, tick);
        return true;
    }
    public void forget(UUID player) { accepted.remove(player); }
    public void clear() { accepted.clear(); }
}
