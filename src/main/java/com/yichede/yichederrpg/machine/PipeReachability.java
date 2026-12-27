package com.yichede.yichederrpg.machine;

import it.unimi.dsi.fastutil.ints.Int2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

import java.util.BitSet;
import java.util.List;
import java.util.Map;

/**
 * Single-threaded routes for one immutable directed topology. Only pipe coordinates and
 * integer indices are retained, never levels, capabilities, machine state or transfer results.
 */
public final class PipeReachability<T> {
    static final int MAX_SOURCES = 64;
    static final int MAX_RESULT_BYTES = 64 * 1024;

    private final Object2IntOpenHashMap<T> ids;
    private final int[] offsets;
    private final int[] links;
    private final int capacity;
    private final Int2ObjectLinkedOpenHashMap<BitSet> rows = new Int2ObjectLinkedOpenHashMap<>(4);
    private int[] queue;

    public PipeReachability(Map<T, List<T>> edges) {
        ids = new Object2IntOpenHashMap<>(edges.size());
        ids.defaultReturnValue(-1);
        for (var entry : edges.entrySet()) {
            ids.putIfAbsent(entry.getKey(), ids.size());
            for (T target : entry.getValue()) ids.putIfAbsent(target, ids.size());
        }
        // Compact adjacency, including sinks that appear only as a destination.
        offsets = new int[ids.size() + 1];
        edges.forEach((source, targets) -> offsets[ids.getInt(source) + 1] = targets.size());
        for (int i = 1; i < offsets.length; i++) offsets[i] += offsets[i - 1];
        links = new int[offsets[ids.size()]];
        edges.forEach((source, targets) -> {
            int index = offsets[ids.getInt(source)];
            for (T target : targets) links[index++] = ids.getInt(target);
        });
        int bytesPerRow = Math.max(1, Math.ceilDiv(ids.size(), Long.SIZE)) * Long.BYTES;
        capacity = Math.min(MAX_SOURCES, MAX_RESULT_BYTES / bytesPerRow);
    }

    public boolean canReach(T from, T to) {
        int source = ids.getInt(from);
        int target = ids.getInt(to);
        if (source < 0 || target < 0) return false;
        if (source == target) return true;
        BitSet seen = rows.getAndMoveToLast(source);
        if (seen != null) return seen.get(target);

        if (queue == null) queue = new int[ids.size()];
        if (capacity > 0 && rows.size() == capacity) {
            seen = rows.removeFirst();
            seen.clear();
        } else {
            seen = new BitSet(ids.size());
        }
        seen.set(source);
        queue[0] = source;
        int tail = 1;
        for (int head = 0; head < tail; head++) {
            int node = queue[head];
            for (int i = offsets[node]; i < offsets[node + 1]; i++) {
                int next = links[i];
                if (seen.get(next)) continue;
                seen.set(next);
                queue[tail++] = next;
            }
        }
        // Extremely large networks still route exactly; don't retain over-budget rows.
        if (capacity > 0) rows.putAndMoveToLast(source, seen);
        return seen.get(target);
    }

    public int cachedSources() { return rows.size(); }
    boolean isCached(T source) { return rows.containsKey(ids.getInt(source)); }

    /** Drop cached results and work space. Changed edges require a new topology. */
    public void clear() {
        rows.clear();
        queue = null;
    }
}
