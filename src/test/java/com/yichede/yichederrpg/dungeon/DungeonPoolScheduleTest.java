package com.yichede.yichederrpg.dungeon;

/** Deterministic share tests. Real time, Minecraft worlds and mods are not involved. */
final class DungeonPoolScheduleTest {
    private DungeonPoolScheduleTest() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    static void verify() {
        check(DungeonPoolSchedule.allowed(true, 22_000_000), "fast boundary");
        check(!DungeonPoolSchedule.allowed(true, 22_000_001), "foreground-only above fast");
        check(DungeonPoolSchedule.allowed(false, 35_000_000), "idle boundary");
        check(!DungeonPoolSchedule.allowed(false, 35_000_001), "no background on slow ticks");
        check(DungeonPoolSchedule.priority(0, 3) < DungeonPoolSchedule.priority(1, 3), "empty first");
        check(DungeonPoolSchedule.priority(2, 3) < DungeonPoolSchedule.priority(3, 3), "base before bonus");

        var pool = new DungeonPoolSchedule();
        pool.observeWait(8, 7);
        check(!pool.congested(8), "normal latency");
        pool.observeWait(Integer.MAX_VALUE - 5, 8);
        check(pool.congested(Integer.MIN_VALUE + 53), "slow request across tick wrap");
        check(!pool.congested(Integer.MIN_VALUE + 54), "slow signal expires");
        pool.observeWait(3, 9);
        pool.reset();
        check(!pool.congested(4), "restart");

        for (boolean encounter : new boolean[]{false, true}) {
            for (int occupied = 0; occupied <= 4; occupied++) {
                for (boolean saturated : new boolean[]{false, true}) {
                    share(occupied, encounter, saturated);
                }
            }
        }
        System.out.println("PASS: 90/10 preparation, bounded requests, foreground and encounter reserve, slow I/O, empty priority");
    }

    private static void share(int occupied, boolean encounter, boolean saturated) {
        var pool = new DungeonPoolSchedule();
        int available = Math.max(0, 4 - occupied - (encounter ? 1 : 0));
        int starts = 0;
        for (int t = 1; t <= 1000; t++) {
            var work = new TerrainTickBudget(18_000_000, encounter, encounter);
            int free = work.limit() - (encounter ? 128 : 0);
            boolean first = pool.beforeEntry(work, occupied, 4);
            int player = 0, background = 0;
            if (!first && saturated) {
                while (work.requestPreparationChunk(occupied + player, 4)) player++;
            }
            if (!first) work.holdPoolEdits();
            int foregroundEdits = first ? 0 : work.claimPreparation(saturated ? 700 : 0);
            pool.begin(work);
            int edits = work.claimPreparation(180);
            check(work.claimPreparation(180) == 0, "cannot reuse share");
            while (work.requestPreparationChunk(occupied + player + background, 4)) background++;
            pool.finish(work);
            if (first || !saturated) {
                while (work.requestPreparationChunk(occupied + player + background, 4)) player++;
                foregroundEdits += work.claimPreparation(700);
            }
            check(foregroundEdits * 10 >= 9 * free && edits == free / 10, "foreground share");
            check(player + background == available && background <= 1, "total starts");
            starts += background;
            check(starts * 10 <= available * t, "credit spent early");
            if (encounter) {
                check(work.hasSlice() && work.requestChunk(), "encounter share");
                work.consumeSlice();
            }
            check(work.editsUsed() <= work.limit(), "combined budget");
        }
        check(starts >= available * 100 - 1, "background can progress under continuous demand");
    }
}
