package com.yichede.yichederrpg.dungeon;

/** Exercise the real-time gate without a server or any sleeps. */
public final class DungeonEntryCountdownTest {
    private static final long SECOND = 1_000_000_000L;

    public static void main(String[] args) {
        if (DungeonEntryCountdown.forRequest(true, 3, 0) != null
                || DungeonEntryCountdown.forRequest(false, 1, 0) != null)
            throw new AssertionError("World events and solo entries must not wait for a party");
        for (long start : new long[]{0, Long.MAX_VALUE - SECOND, -2 * SECOND}) {
            var timer = DungeonEntryCountdown.forRequest(false, 2, start);
            for (int elapsed = 0; elapsed <= 5; elapsed++) {
                long now = start + elapsed * SECOND;
                expect(5 - elapsed, timer.poll(now));
                expect(-1, timer.poll(now + SECOND - 1));
                expect(5 - elapsed, timer.remaining(now + SECOND - 1));
            }
            expect(-1, timer.poll(start + 40 * SECOND));
        }
        var late = DungeonEntryCountdown.forRequest(false, 4, 0);
        expect(5, late.poll(0));
        expect(2, late.poll(3 * SECOND));
        expect(0, late.poll(6 * SECOND));
        expect(-1, late.poll(6 * SECOND));
        System.out.println("Dungeon entry countdown checks passed");
    }

    private static void expect(int expected, int actual) {
        if (expected != actual) throw new AssertionError("Expected " + expected + ", got " + actual);
    }
}
