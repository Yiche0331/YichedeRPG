package com.yichede.yichederrpg.monster.client;

import com.yichede.yichederrpg.api.Rarity;

import java.util.LinkedHashMap;
import java.util.concurrent.TimeUnit;

public final class MonsterClientData {

    private static final int MAX_ENTRIES = 2048;
    static final long TTL = TimeUnit.MINUTES.toNanos(10);
    // Ordered by last update (not by reads). putLast also moves refreshed IDs to the tail.
    private static final LinkedHashMap<Integer, CacheEntry> MONSTERS = new LinkedHashMap<>();

    private MonsterClientData() {}

    public static void update(int entityId, int rarityIndex, int level) {
        update(entityId, rarityIndex, level, System.nanoTime());
    }

    static synchronized void update(int entityId, int rarityIndex, int level, long now) {
        MONSTERS.putLast(entityId, new CacheEntry(
                new MonsterInfo(Rarity.fromIndex(rarityIndex), Math.max(1, level)), now));
        // A burst after a long pause cannot turn one packet into a full sweep.
        for (int i = 0; i < 4 && !MONSTERS.isEmpty(); i++) {
            if (MONSTERS.size() <= MAX_ENTRIES && now - MONSTERS.firstEntry().getValue().updatedAt <= TTL) break;
            MONSTERS.pollFirstEntry();
        }
    }

    public static MonsterInfo get(int entityId) {
        return get(entityId, System.nanoTime());
    }

    static synchronized MonsterInfo get(int entityId, long now) {
        CacheEntry entry = MONSTERS.get(entityId);
        if (entry == null) return null;
        if (now - entry.updatedAt > TTL) {
            MONSTERS.remove(entityId);
            return null;
        }
        return entry.info;
    }

    public static synchronized void remove(int entityId) {
        MONSTERS.remove(entityId);
    }

    public static synchronized void clear() {
        MONSTERS.clear();
    }

    public record MonsterInfo(Rarity rarity, int level) {}
    private record CacheEntry(MonsterInfo info, long updatedAt) {}
}
