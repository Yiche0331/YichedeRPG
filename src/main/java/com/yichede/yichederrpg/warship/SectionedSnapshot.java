package com.yichede.yichederrpg.warship;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToLongFunction;

/**
 * Copy-on-write sections: a published snapshot stays valid for in-flight render frames.
 * Only a section touched since the previous publish is copied. Use on the client thread.
 */
public final class SectionedSnapshot<K, V> {
    private final ToLongFunction<K> sectionKey;
    private Map<Long, Map<K, V>> published = Map.of();
    private final Map<Long, Map<K, V>> dirty = new HashMap<>();

    public SectionedSnapshot(ToLongFunction<K> sectionKey) {
        this.sectionKey = sectionKey;
    }

    public V get(K key) {
        long section = sectionKey.applyAsLong(key);
        return dirty.getOrDefault(section, published.getOrDefault(section, Map.of())).get(key);
    }

    public void put(K key, V value) {
        Objects.requireNonNull(value);
        if (!Objects.equals(get(key), value)) {
            writableSection(key).put(key, value);
        }
    }

    public void remove(K key) {
        if (get(key) != null) {
            writableSection(key).remove(key);
        }
    }

    private Map<K, V> writableSection(K key) {
        long section = sectionKey.applyAsLong(key);
        return dirty.computeIfAbsent(section,
                ignored -> new HashMap<>(published.getOrDefault(section, Map.of())));
    }

    public Map<Long, Map<K, V>> snapshot() {
        if (!dirty.isEmpty()) {
            Map<Long, Map<K, V>> next = new HashMap<>(published);
            dirty.forEach((section, values) -> {
                if (values.isEmpty()) {
                    next.remove(section);
                } else {
                    next.put(section, Map.copyOf(values));
                }
            });
            published = Map.copyOf(next);
            dirty.clear();
        }
        return published;
    }

    public void clear() {
        dirty.clear();
        published = Map.of();
    }
}
