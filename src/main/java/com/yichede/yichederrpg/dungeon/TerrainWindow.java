package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import com.yichede.yichederrpg.registry.ModTerrainTickets;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;

/** One server-thread construction window. Never retains a level or assumes a completed load stays warm. */
final class TerrainWindow {
    static final int RENEW_AFTER = 32; // PRELOAD expires at 60; four foreground jobs take turns.
    static final int MAX_RENEWALS = 6;

    interface Access {
        /** null means deferred by the shared start or in-flight budget. */
        CompletableFuture<?> request(ChunkPos chunk);
        default CompletableFuture<?> recover(ChunkPos chunk) { return request(chunk); }
        boolean loaded(ChunkPos chunk);
        void renew(ChunkPos chunk);
    }

    private final DungeonFootprints.Plan plan;
    private final int[] renewed;
    private final ArrayList<CompletableFuture<?>> active = new ArrayList<>(4);
    private int next, rotation, progress;
    private int lastTurn, recovery = -1, recoveryLimit;
    private boolean visited;

    TerrainWindow(DungeonFootprints.Plan plan) {
        this.plan = plan;
        renewed = new int[plan.hot()];
    }

    void advanced(int applied) { progress += applied; }

    /** Called once at most per job turn, even during construction. Background pauses do no work.
     * Only extend tickets for live chunks, never start an unbudgeted reload on a missed renewal. */
    void maintain(Access world, int now) {
        int hot = Math.min(next, renewed.length);
        int left = MAX_RENEWALS;
        for (int n = 0; n < hot && left > 0; n++) {
            int i = rotation++;
            if (rotation >= hot) rotation = 0;
            if (now - renewed[i] < RENEW_AFTER || progress >= plan.lastUse().get(i)) continue;
            ChunkPos p = plan.chunks().get(i);
            left--;
            if (world.loaded(p)) {
                world.renew(p);
                renewed[i] = now;
            }
        }
    }

    // A pause can start at any point in the renewal cycle. Do not assume a fresh ticket.
    private boolean ticketsMayHaveExpired(int now) {
        int hot = Math.min(next, renewed.length);
        for (int i = 0; i < hot; i++)
            if (progress < plan.lastUse().get(i) && now - renewed[i] >= ModTerrainTickets.PRELOAD_TICKS) return true;
        return false;
    }

    /** When a pause may have exhausted tickets, re-check only the still-needed prefix.
     * An unfinished request must settle before its position can be probed again. */
    boolean readyAfterPause(Access world, int now, int concurrency) {
        // A busy server may pause the pool between every recovery slice. Do not rewind the
        // cursor when later chunks are still cold: each read is guarded again during edits.
        if (recovery < 0 && visited && now - lastTurn > DungeonManager.ENTRY_PREPARATION_WINDOW
                && ticketsMayHaveExpired(now)) {
            recovery = 0;
            recoveryLimit = Math.min(next, renewed.length);
        }
        visited = true;
        lastTurn = now;
        maintain(world, now);
        if (recovery < 0) return true;
        drain();
        if (recovery == 0 && !active.isEmpty()) return false;
        int probes = 0;
        while (recovery < recoveryLimit && active.size() < concurrency && probes++ < MAX_RENEWALS) {
            int i = recovery;
            if (progress < plan.lastUse().get(i)) {
                var p = plan.chunks().get(i);
                if (!world.loaded(p)) {
                    var future = world.recover(p);
                    if (future == null) return false;
                    active.add(future);
                    renewed[i] = now;
                }
            }
            recovery++;
        }
        if (recovery < recoveryLimit || !active.isEmpty()) return false;
        recovery = -1;
        return true;
    }

    /** A cooled background site must not pin completed chunk results. The shared tracker
     * still owns any live requests. Re-probe the usable prefix before the next work slice. */
    void suspend() {
        active.clear();
        recovery = 0;
        recoveryLimit = Math.min(next, renewed.length);
    }

    private void drain() {
        for (int i = active.size() - 1; i >= 0; i--) {
            var future = active.get(i);
            if (!future.isDone()) continue;
            if (TerrainChunkBridge.failed(future)) throw new IllegalStateException("Dungeon preload failed");
            active.remove(i);
        }
    }

    boolean advance(Access world, int now, int concurrency) {
        if (!readyAfterPause(world, now, concurrency)) return false;
        drain();
        // Bound starts even on a fully resident site, but don't wait a turn for an already
        // successful future (important for the outer-island survey and prepared entries).
        int attempts = concurrency - active.size();
        while (next < plan.chunks().size() && attempts-- > 0) {
            ChunkPos chunk = plan.chunks().get(next);
            var load = world.request(chunk);
            if (load == null) break;
            if (next < renewed.length) renewed[next] = now;
            if (!load.isDone()) active.add(load);
            else if (TerrainChunkBridge.failed(load)) throw new IllegalStateException("Dungeon preload failed");
            next++;
        }
        return next == plan.chunks().size() && active.isEmpty();
    }
}
