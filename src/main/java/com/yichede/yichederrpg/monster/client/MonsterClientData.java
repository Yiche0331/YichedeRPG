package com.yichede.yichederrpg.monster.client;

import com.yichede.yichederrpg.api.Rarity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class MonsterClientData {

    private static final int MAX_ENTRIES = 2048;
    private static final long ENTRY_TTL_MILLIS = 10L * 60L * 1000L;
    private static final Map<Integer, CacheEntry> MONSTERS = new ConcurrentHashMap<>();

    private MonsterClientData() {}

    public static void update(int entityId, int rarityIndex, int level) {
        long now = System.currentTimeMillis();
        MONSTERS.put(entityId, new CacheEntry(
                new MonsterInfo(Rarity.fromIndex(rarityIndex), Math.max(1, level)), now));
        prune(now);
    }

    public static MonsterInfo get(int entityId) {
        CacheEntry entry = MONSTERS.get(entityId);
        if (entry == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        if (now - entry.lastAccessMillis() > ENTRY_TTL_MILLIS) {
            MONSTERS.remove(entityId, entry);
            return null;
        }
        return entry.info();
    }

    public static void remove(int entityId) {
        MONSTERS.remove(entityId);
    }

    public static void clear() {
        MONSTERS.clear();
    }

    private static void prune(long now) {
        MONSTERS.entrySet().removeIf(entry -> now - entry.getValue().lastAccessMillis() > ENTRY_TTL_MILLIS);
        if (MONSTERS.size() <= MAX_ENTRIES) {
            return;
        }
        MONSTERS.entrySet().stream()
                .sorted(Map.Entry.comparingByValue((left, right) -> Long.compare(left.lastAccessMillis(), right.lastAccessMillis())))
                .limit(MONSTERS.size() - MAX_ENTRIES)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(MONSTERS::remove);
    }

    public record MonsterInfo(Rarity rarity, int level) {}
    private record CacheEntry(MonsterInfo info, long lastAccessMillis) {}
}







