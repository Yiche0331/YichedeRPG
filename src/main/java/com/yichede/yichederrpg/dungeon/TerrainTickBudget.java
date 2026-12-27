package com.yichede.yichederrpg.dungeon;

/** World-independent counters exercised by offline regression; shared once per server tick. */
public final class TerrainTickBudget {
    private final int limit;
    private final int reserved;
    private int remaining;
    private int chunkStarts;
    private int encounterStarts;
    private final boolean reserveChunk;

    public TerrainTickBudget() {
        this(0, false, false);
    }

    public TerrainTickBudget(long tickNanos, boolean encounters, boolean reserveChunk) {
        boolean busy = tickNanos > 35_000_000L;
        boolean overloaded = tickNanos > 45_000_000L;
        limit = overloaded ? 384 : busy ? 640 : BudgetedTerrainWork.EDITS_PER_TICK;
        remaining = limit;
        reserved = encounters ? BudgetedTerrainWork.SLICE : 0;
        chunkStarts = overloaded ? 2 : busy ? 3 : 4;
        encounterStarts = BudgetedTerrainWork.MAX_CHUNK_REQUESTS;
        this.reserveChunk = encounters && reserveChunk;
    }

    /** One foreground job (or an idle pool job) goes first. Preserve a slice for active encounters. */
    public int claimPreparation(int wanted) {
        if (wanted < 0) throw new IllegalArgumentException("Negative work");
        int allowed = Math.min(wanted, Math.max(0, remaining - reserved));
        remaining -= allowed;
        return allowed;
    }

    public boolean requestPreparationChunk(int inFlight, int maxInFlight) {
        int reserve = reserveChunk ? 1 : 0;
        if (chunkStarts <= reserve || inFlight >= maxInFlight - reserve) return false;
        chunkStarts--;
        return true;
    }

    public boolean hasSlice() { return remaining >= BudgetedTerrainWork.SLICE; }
    public void consumeSlice() {
        if (!hasSlice()) throw new IllegalStateException("Terrain budget exceeded");
        remaining -= BudgetedTerrainWork.SLICE;
    }
    public boolean requestChunk() {
        if (encounterStarts <= 0 || chunkStarts <= 0) return false;
        encounterStarts--;
        chunkStarts--;
        return true;
    }
    public int limit() { return limit; }
    public int editsUsed() { return limit - remaining; }
}
