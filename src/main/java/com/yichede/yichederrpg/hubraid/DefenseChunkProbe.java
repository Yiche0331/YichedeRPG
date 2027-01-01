package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.block.state.BlockState;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/** One in-flight chunk per pass. Never wait on a future or retain chunk objects between turns. */
final class DefenseChunkProbe implements DefenseScan.Probe {
    private final ServerLevel level;
    private final Predicate<BlockState> match;
    private final boolean load;
    private final Pending pending;
    private LevelChunk chunk;
    private LevelChunkSection section;

    static final class Pending {
        private CompletableFuture<?> future;
        private long retryAt;
    }

    DefenseChunkProbe(ServerLevel level, boolean load, Pending pending, Predicate<BlockState> match) {
        this.level = level;
        this.load = load;
        this.pending = pending;
        this.match = match;
    }

    @Override public boolean ready(int cx, int cz) {
        var source = level.getChunkSource();
        if (pending.future != null && pending.future.isDone()) {
            var done = pending.future;
            pending.future = null;
            if (TerrainChunkBridge.failed(done)) {
                pending.retryAt = level.getGameTime() + 100;
                YiCheDeRPG.LOGGER.warn("Hub defense scan: chunk request failed in {}, retrying in 100 ticks",
                        level.dimension());
            }
        }
        chunk = source.getChunkNow(cx, cz);
        if (chunk != null) return true;
        if (load && pending.future == null && level.getGameTime() >= pending.retryAt) {
            pending.future = TerrainChunkBridge.preload(level, cx, cz);
        }
        return false;
    }

    @Override public boolean mayContain(int sy) {
        if (sy < chunk.getMinSectionY() || sy > chunk.getMaxSectionY()) return false;
        section = chunk.getSection(sy - chunk.getMinSectionY());
        return section.maybeHas(match);
    }

    @Override public boolean matches(int x, int y, int z) {
        return match.test(section.getBlockState(x & 15, y & 15, z & 15));
    }

    /** Called by the scan's synchronous found callback before it advances to another section. */
    BlockState confirmedState(BlockPos pos) {
        return section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }
}
