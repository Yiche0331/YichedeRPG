package com.yichede.yichederrpg.dungeon;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Server-thread owners of shared terrain tickets. Renewals are not additional owners. */
final class TerrainLeases<K> {
    private final Map<K, Integer> counts = new HashMap<>();

    private final Map<K, CompletableFuture<?>> pending = new HashMap<>();

    // A completed request is no longer reusable. It remains visible to the jobs that issued it.
    CompletableFuture<?> pending(K key) {
        var future = pending.get(key);
        if (future != null && future.isDone()) pending.remove(key);
        else return future;
        return null;
    }

    void track(K key, CompletableFuture<?> future) {
        if (!counts.containsKey(key)) throw new IllegalStateException("Unowned load");
        if (!future.isDone()) pending.put(key, future);
    }

    /** A second job can arrive after the first load is already FULL. It must retain
     * the shared ticket before the original job can release it. Never force a player-loaded chunk. */
    boolean retainIfOwned(K key) {
        Integer owners = counts.get(key);
        if (owners == null) return false;
        counts.put(key, owners + 1);
        return true;
    }

    void acquire(K key) {
        counts.merge(key, 1, Integer::sum);
    }

    /** Only the last owner may remove the shared ticket. */
    boolean release(K key) {
        Integer owners = counts.get(key);
        if (owners == null) throw new IllegalStateException("Releasing an unowned terrain ticket");
        if (owners == 1) {
            counts.remove(key);
            pending.remove(key);
            return true;
        }
        counts.put(key, owners - 1);
        return false;
    }
}
