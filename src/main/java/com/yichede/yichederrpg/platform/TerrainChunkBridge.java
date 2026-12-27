package com.yichede.yichederrpg.platform;

import com.yichede.yichederrpg.registry.ModTerrainTickets;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Server-thread only. The 26.4.1 getChunkFuture implementation waits on the calling server thread.
 * Radius zero schedules FULL for this chunk without that wait. Loading tickets do not simulate. */
public final class TerrainChunkBridge {
    private TerrainChunkBridge() {}

    public static CompletableFuture<?> preload(ServerLevel level, int cx, int cz) {
        var source = level.getChunkSource();
        var pos = new ChunkPos(cx, cz);
        var ticket = ModTerrainTickets.PRELOAD.get();
        if (source.getChunkNow(cx, cz) == null) return source.addTicketAndLoadWithRadius(ticket, pos, 0);
        source.addTicketWithRadius(ticket, pos, 0);
        return CompletableFuture.completedFuture(null);
    }

    /** The caller must have checked FULL this turn; never use this to start a load. */
    public static void renew(ServerLevel level, ChunkPos pos) {
        level.getChunkSource().addTicketWithRadius(ModTerrainTickets.PRELOAD.get(), pos, 0);
    }

    public static boolean failed(CompletableFuture<?> future) {
        if (!future.isDone()) return false;
        return future.isCompletedExceptionally()
                || (future.resultNow() instanceof ChunkResult<?> result && !result.isSuccess());
    }
}
