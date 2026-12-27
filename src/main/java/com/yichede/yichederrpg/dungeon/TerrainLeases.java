package com.yichede.yichederrpg.dungeon;

import java.util.HashMap;
import java.util.Map;

/** Server-thread owners of shared terrain tickets. Renewals are not additional owners. */
final class TerrainLeases<K> {
    private final Map<K, Integer> counts = new HashMap<>();

    void acquire(K key) {
        counts.merge(key, 1, Integer::sum);
    }

    /** Only the last owner may remove the shared ticket. */
    boolean release(K key) {
        Integer owners = counts.get(key);
        if (owners == null) throw new IllegalStateException("Releasing an unowned terrain ticket");
        if (owners == 1) {
            counts.remove(key);
            return true;
        }
        counts.put(key, owners - 1);
        return false;
    }
}
