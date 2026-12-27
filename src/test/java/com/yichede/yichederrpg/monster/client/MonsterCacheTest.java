package com.yichede.yichederrpg.monster.client;

import static com.yichede.yichederrpg.monster.client.MonsterClientData.*;

public final class MonsterCacheTest {
    public static void main(String[] args) {
        clear();
        for (int i = 0; i < 2048; i++) update(i, 1, i, 0);
        update(0, 2, 19, 1);
        require(get(1, 2) != null, "read oldest");
        update(2048, 2, 0, 3);
        require(get(1, 3) == null && get(0, 3).level() == 19, "update order, not read order");
        require(get(2048, 3).level() == 1, "clamp");
        for (int i = 2049; i <= 12288; i++) update(i, 2, i, 4);
        for (int i = 0; i <= 12288; i++) require((get(i, 5) != null) == (i > 12288 - 2048), "capacity");
        require(get(12000, TTL + 4) != null, "inclusive expiry");
        update(19, 1, 100, TTL + 5);
        require(get(12000, TTL + 5) == null && get(19, TTL + 5) != null, "lazy expiry");
        remove(19);
        require(get(19, TTL + 5) == null, "untrack");
        update(19, 1, 21, TTL + 6);
        clear();
        require(get(19, TTL + 7) == null, "world change");
        System.out.println("Monster cache: update order, TTL, cap, untrack and clear passed");
    }
    private static void require(boolean ok, String reason) { if (!ok) throw new AssertionError(reason); }
}
