package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** One ordered structure recipe. Recording never touches the level, even on a worker. */
final class HubBuildPlan {
    private static final int MAX_STEPS_PER_TICK = 768;
    private final List<Step> steps = new ArrayList<>();
    private int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
    private int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;

    private record Step(BlockPos pos, BlockState state, int flags, List<String> sign) {
        void apply(ServerLevel level) {
            if (sign != null) {
                HubIslandGenerator.setSignLines(level, pos, sign);
                return;
            }
            BlockState before = level.getBlockState(pos);
            if (before == state || before.hasBlockEntity() && level.getBlockEntity(pos) instanceof Container) return;
            level.setBlock(pos, state, flags);
        }
    }

    void setBlock(BlockPos pos, BlockState state, int flags) {
        minX = Math.min(minX, pos.getX());
        maxX = Math.max(maxX, pos.getX());
        minZ = Math.min(minZ, pos.getZ());
        maxZ = Math.max(maxZ, pos.getZ());
        steps.add(new Step(pos.immutable(), state, flags, null));
    }

    void sign(BlockPos pos, String... keys) {
        steps.add(new Step(pos.immutable(), null, 0, List.of(keys)));
    }

    Window window() {
        return new Window(minX, minZ, maxX, maxZ);
    }

    /** Only for explicit administrative repairs and existing-world migration. */
    void applyAll(ServerLevel level) {
        for (Step step : steps) step.apply(level);
    }

    boolean applyBatch(ServerLevel level, HubIslandSavedData saved, long deadlineNanos) {
        int cursor = saved.structureCursor();
        if (cursor > steps.size()) cursor = 0;
        int end = Math.min(cursor + MAX_STEPS_PER_TICK, steps.size());
        while (cursor < end) {
            steps.get(cursor++).apply(level);
            if ((cursor & 15) == 0 && System.nanoTime() >= deadlineNanos) break;
        }
        saved.setStructureCursor(cursor);
        return cursor == steps.size();
    }

    /** Includes a halo for neighbor notifications. Tickets expire without simulating entities. */
    static final class Window {
        private final ChunkPos[] chunks;
        private final long[] nextRequest;

        Window(int minX, int minZ, int maxX, int maxZ) {
            int left = (minX - 1) >> 4, right = (maxX + 1) >> 4;
            int back = (minZ - 1) >> 4, front = (maxZ + 1) >> 4;
            chunks = new ChunkPos[(right - left + 1) * (front - back + 1)];
            nextRequest = new long[chunks.length];
            int n = 0;
            for (int x = left; x <= right; x++) {
                for (int z = back; z <= front; z++) chunks[n++] = new ChunkPos(x, z);
            }
        }

        boolean ready(ServerLevel level) {
            long now = level.getServer().getTickCount();
            int available = 4;
            boolean ready = true;
            for (int i = 0; i < chunks.length; i++) {
                ChunkPos pos = chunks[i];
                if (level.getChunkSource().getChunkNow(pos.x(), pos.z()) == null) {
                    ready = false;
                    if (available > 0 && now >= nextRequest[i]) {
                        TerrainChunkBridge.preload(level, pos.x(), pos.z());
                        available--;
                        nextRequest[i] = now + 30;
                    }
                } else if (now >= nextRequest[i]) {
                    TerrainChunkBridge.renew(level, pos);
                    nextRequest[i] = now + 30;
                }
            }
            return ready;
        }
    }
}
