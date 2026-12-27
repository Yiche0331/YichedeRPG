package com.yichede.yichederrpg.dungeon;

import java.util.HashMap;
import java.util.Random;

public final class TerrainLeaseTest {
    private record Key(int dimension, int chunk) {}
    public static void run() {
        var leases = new TerrainLeases<Key>();
        var shared = new Key(0, 42);
        var mirror = new Key(1, 42);
        leases.acquire(shared);
        leases.acquire(shared);
        leases.acquire(mirror);
        if (leases.release(shared) || !leases.release(mirror)) throw new AssertionError("scope isolation");
        leases.acquire(shared); // resume before another owner finishes
        if (leases.release(shared) || !leases.release(shared)) throw new AssertionError("last release");
        try {
            leases.release(shared);
            throw new AssertionError("double release");
        } catch (IllegalStateException expected) { /* detected */ }

        var reference = new HashMap<Key, Integer>();
        var random = new Random(195);
        for (int i = 0; i < 20_000; i++) {
            var key = new Key(random.nextInt(3), random.nextInt(32));
            if (!reference.containsKey(key) || random.nextBoolean()) {
                leases.acquire(key);
                reference.merge(key, 1, Integer::sum);
            } else {
                int before = reference.get(key);
                if (before == 1) reference.remove(key); else reference.put(key, before - 1);
                if (leases.release(key) != (before == 1)) throw new AssertionError("premature removal");
            }
        }
        reference.forEach((key, count) -> {
            for (int i = count; i > 0; i--)
                if (leases.release(key) != (i == 1)) throw new AssertionError("owner leak");
        });
    }
}
