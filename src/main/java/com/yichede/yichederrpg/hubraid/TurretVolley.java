package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** One firing window, owned by the active raid. No retained entity or world references. */
final class TurretVolley {
    private static final int NEW_TICKETS_PER_TICK = 2;
    final ArrayDeque<BlockPos> pending = new ArrayDeque<>();
    final Set<UUID> hit = new HashSet<>();
    private final Set<Long> requested = new HashSet<>();
    private int requests;
    private long tick = Long.MIN_VALUE;

    void resetVolley() {
        pending.clear();
        hit.clear();
        requested.clear();
    }

    void beginTick(long now) {
        if (now != tick) {
            tick = now;
            requests = 0;
        }
    }

    boolean budgetSpent() {
        return requests >= NEW_TICKETS_PER_TICK;
    }

    LevelChunk prepare(ServerLevel home, BlockPos pos) {
        int x = pos.getX() >> 4, z = pos.getZ() >> 4;
        var chunk = home.getChunkSource().getChunkNow(x, z);
        if (chunk == null && !budgetSpent() && requested.add(HubDefenseIndex.chunkKey(pos))) {
            requests++;
            TerrainChunkBridge.preload(home, x, z);
        }
        // Renew only an actively targeted position. The ticket never simulates entities.
        if (chunk != null && home.players().isEmpty() && requested.add(HubDefenseIndex.chunkKey(pos))) {
            TerrainChunkBridge.renew(home, new ChunkPos(x, z));
        }
        return chunk;
    }
}
