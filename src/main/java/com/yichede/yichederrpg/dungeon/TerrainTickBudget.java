package com.yichede.yichederrpg.dungeon;

/** World-independent counters exercised by offline regression; shared once per server tick. */
public final class TerrainTickBudget {
    private int edits = BudgetedTerrainWork.EDITS_PER_TICK;
    private int requests = BudgetedTerrainWork.MAX_CHUNK_REQUESTS;
    public boolean hasSlice() { return edits >= BudgetedTerrainWork.SLICE; }
    public void consumeSlice() {
        if (!hasSlice()) throw new IllegalStateException("Terrain budget exceeded");
        edits -= BudgetedTerrainWork.SLICE;
    }
    public boolean requestChunk() {
        if (requests <= 0) return false;
        requests--; return true;
    }
    public int editsUsed() { return BudgetedTerrainWork.EDITS_PER_TICK - edits; }
}
