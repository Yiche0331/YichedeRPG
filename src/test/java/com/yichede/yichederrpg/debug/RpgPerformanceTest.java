package com.yichede.yichederrpg.debug;

public final class RpgPerformanceTest {
    public static void main(String[] args) throws Exception {
        var ships = RpgPerformance.SHIPS;
        check(ships.sample() == null);
        RpgPerformance.start();
        for (int i = 1; i <= 1201; i++) {
            ships.record(i);
            ships.record(i == 1 ? 100_000 : 1);
            RpgPerformance.finishTick();
        }
        var result = ships.stats();
        check(result.calls() == 2400 && result.mean() == 602.5 && result.peak() == 1202 && result.p95() == 1142);
        check(RpgPerformance.SKILLS.stats().peak() == 0);
        RpgPerformance.clear();
        check(ships.stats().calls() == 0);
        Thread worker = Thread.startVirtualThread(() -> { try (var ignored = ships.sample()) {} });
        worker.join();
        try (var ignored = ships.sample()) { throw new IllegalStateException(); }
        catch (IllegalStateException expected) { }
        RpgPerformance.finishTick();
        check(ships.stats().calls() == 1 && RpgPerformance.report().size() == 2);
        RpgPerformance.stop();
        check(ships.sample() == null && ships.stats().calls() == 1);
        RpgPerformance.start();
        check(ships.stats().calls() == 0);
        RpgPerformance.terrainRequest(false);
        RpgPerformance.terrainRequest(true);
        RpgPerformance.terrainRenewed();
        RpgPerformance.terrainRenewed();
        RpgPerformance.finishTick();
        check(RpgPerformance.report().getLast().endsWith("預載請求 1｜按需補載 1｜續期 2"));
        for (int i = 0; i < 1200; i++) RpgPerformance.finishTick();
        check(RpgPerformance.report().size() == 1);
        RpgPerformance.DungeonWait.PREPARED.completed(100_000_000L);
        RpgPerformance.DungeonWait.REFILL.completed(3_500_000_000L);
        RpgPerformance.finishTick();
        RpgPerformance.DungeonWait.PREPARED.completed(300_000_000L);
        Thread offThread = Thread.startVirtualThread(() -> RpgPerformance.DungeonWait.FRESH.completed(1));
        offThread.join();
        RpgPerformance.finishTick();
        check(RpgPerformance.report().contains("副本已備入場｜2 場｜平均 0.20 秒｜P95 0.30 秒"));
        check(RpgPerformance.report().contains("副本背景補場｜1 場｜平均 3.50 秒｜P95 3.50 秒"));
        check(RpgPerformance.report().size() == 3);
        for (int i = 0; i < 1200; i++) RpgPerformance.finishTick();
        check(RpgPerformance.report().size() == 1);
        RpgPerformance.stop();
        RpgPerformance.DungeonWait.FRESH.completed(100);
        RpgPerformance.start();
        RpgPerformance.finishTick();
        check(RpgPerformance.report().size() == 1);
        RpgPerformance.stop();
        System.out.println("Sampling: 1200-tick window, P95, thread isolation, scope close, reset and stop passed");
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
