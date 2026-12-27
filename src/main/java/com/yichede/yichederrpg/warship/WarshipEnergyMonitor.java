package com.yichede.yichederrpg.warship;

/** One-second actual draw window; fuel stores are never duplicated here. */
public final class WarshipEnergyMonitor {
    public static final int FLIGHT = 0, BOOST = 1, SHIELD = 2, WEAPON = 3;
    private final int[] pending = new int[4];
    private final int[] last = new int[4];
    public void record(int system, int amount) { pending[system] = (int) Math.min(Integer.MAX_VALUE, (long) pending[system] + Math.max(0, amount)); }
    public void sample() { System.arraycopy(pending, 0, last, 0, 4); java.util.Arrays.fill(pending, 0); }
    public int rate(int system) { return last[system]; }
    public int total() { long n = 0; for (int value : last) n += value; return (int) Math.min(Integer.MAX_VALUE, n); }
}
