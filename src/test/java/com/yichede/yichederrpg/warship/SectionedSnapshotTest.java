package com.yichede.yichederrpg.warship;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Standalone regression checks; does not bootstrap Minecraft or launch a client. */
public final class SectionedSnapshotTest {
    public static void main(String[] args) {
        SectionedSnapshot<Integer, String> cache = new SectionedSnapshot<>(key -> key / 4096);
        for (int i = 0; i < 32768; i++) {
            cache.put(i, "stone");
        }
        var first = cache.snapshot();
        check(first.size() == 8, "32768 blocks span eight test sections");
        check(first == cache.snapshot(), "unchanged frames reuse the same snapshot");
        cache.put(17, "glass");
        cache.remove(18);
        var modified = cache.snapshot();
        check(first.get(0L).get(17).equals("stone"), "old frame remains unchanged");
        check(first.get(0L).containsKey(18), "removal cannot mutate the old frame");
        check(modified.get(0L).get(17).equals("glass"), "changed block is published");
        check(!modified.get(0L).containsKey(18), "removed block disappears");
        for (long section = 1; section < 8; section++) {
            check(first.get(section) == modified.get(section), "untouched section identity retained");
        }
        cache.put(17, "glass");
        cache.remove(18);
        check(modified == cache.snapshot(), "no-op writes must not invalidate a frame");
        for (int i = 4096; i < 8192; i++) {
            cache.remove(i);
        }
        check(!cache.snapshot().containsKey(1L), "empty section disappears");
        check(first.get(1L).size() == 4096, "old section survives deletion");
        cache.clear();
        check(cache.snapshot().isEmpty(), "full replacement clears prior sections");
        cache.put(32767, "core");
        check(cache.snapshot().size() == 1, "replacement cannot resurrect deleted sections");

        // Compare a changing hull to a plain reference map across many published frames.
        cache.clear();
        Map<Integer, String> reference = new HashMap<>();
        Random random = new Random(148149);
        for (int batch = 0; batch < 100; batch++) {
            var savedFrame = cache.snapshot();
            Map<Integer, String> savedValues = flatten(savedFrame);
            for (int edit = 0; edit < 100; edit++) {
                int position = random.nextInt(32768);
                if (random.nextBoolean()) {
                    String value = "state" + random.nextInt(8);
                    cache.put(position, value);
                    reference.put(position, value);
                } else {
                    cache.remove(position);
                    reference.remove(position);
                }
            }
            check(flatten(cache.snapshot()).equals(reference), "batched edits match reference");
            check(flatten(savedFrame).equals(savedValues), "older published frame is immutable");
        }
        System.out.println("PASS: 32768-block section reuse, replacement, deletion, and 10000 randomized edits.");
    }

    private static Map<Integer, String> flatten(Map<Long, Map<Integer, String>> sections) {
        Map<Integer, String> result = new HashMap<>();
        sections.values().forEach(result::putAll);
        return result;
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
