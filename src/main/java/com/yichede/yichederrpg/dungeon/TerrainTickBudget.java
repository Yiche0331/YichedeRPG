package com.yichede.yichederrpg.dungeon;

/** World-independent counters exercised by offline regression; shared once per server tick. */
public final class TerrainTickBudget {
    private final int limit;
    private final int reserved;
    private int remaining;
    private int chunkStarts;
    private int encounterStarts;
    private final boolean reserveChunk;
    private int heldForPool;
    private int sharedEdits = -1;
    private int sharedChunks;
    private int poolStarts;
    private boolean poolBlocked;

    // Only hold edits when a pool job has reached its placement phase. Otherwise
    // the foreground can use everything except the encounter reserve.
    void holdPoolEdits() {
        heldForPool = (limit - reserved) / DungeonPoolSchedule.SHARE;
    }

    /** Called only on a low-load turn with an actual queue. Do not touch the encounter slice. */
    void beginPoolShare(boolean allowChunk) {
        heldForPool = 0;
        sharedEdits = (limit - reserved) / DungeonPoolSchedule.SHARE;
        sharedChunks = allowChunk ? 1 : 0;
    }

    void endPoolShare() {
        sharedEdits = -1;
    }

    int startsLeft() { return chunkStarts; }
    int poolStarts() { return poolStarts; }
    boolean poolBlocked() { return poolBlocked; }

    int availableStarts(int inFlight, int maxInFlight) {
        return Math.max(0, Math.min(chunkStarts, maxInFlight - inFlight) - (reserveChunk ? 1 : 0));
    }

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

    /** A shared background turn can use at most a tenth of the preparation budget. */
    public int claimPreparation(int wanted) {
        if (wanted < 0) throw new IllegalArgumentException("Negative work");
        int allowed = Math.min(wanted, Math.max(0, remaining - reserved - heldForPool));
        if (sharedEdits >= 0) {
            allowed = Math.min(allowed, sharedEdits);
            sharedEdits -= allowed;
        }
        remaining -= allowed;
        return allowed;
    }

    public boolean requestPreparationChunk(int inFlight, int maxInFlight) {
        if (availableStarts(inFlight, maxInFlight) == 0) {
            if (sharedEdits >= 0 && sharedChunks > 0) poolBlocked = true;
            return false;
        }
        if (sharedEdits >= 0) {
            if (sharedChunks == 0) return false;
            sharedChunks--;
            poolStarts++;
        }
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
