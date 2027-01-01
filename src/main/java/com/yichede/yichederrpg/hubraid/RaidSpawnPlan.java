package com.yichede.yichederrpg.hubraid;

import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.platform.TerrainChunkBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/** Select once, then wait for just the columns in this batch. Never reroll a position
 * because its chunk happens to be cold. No levels, entities or futures retained. */
final class RaidSpawnPlan {
    private static final int ATTEMPTS = 18;
    private final Map<Long, Long> requests = new HashMap<>();
    private final BlockPos[][] columns;
    final int wave;
    final int direction;
    final int count;
    final boolean boss;

    RaidSpawnPlan(int wave, int direction, int count, boolean boss, Random random) {
        this.wave = wave;
        this.direction = direction;
        this.count = count;
        this.boss = boss;
        columns = new BlockPos[count + (boss ? 1 : 0)][];
        for (int i = 0; i < count; i++) columns[i] = candidates(direction, i, count, random);
        if (boss) columns[count] = candidates(direction, 0, 1, random);
    }

    static BlockPos[] candidates(int direction, int index, int count, Random random) {
        double baseAngle = direction * Math.PI * 0.5D;
        double spread = count <= 1 ? 0.0D : ((index + 0.5D) / count - 0.5D) * 0.52D;
        double angle = baseAngle + spread + (random.nextDouble() - 0.5D) * 0.12D;
        double radius = 92.0D + random.nextDouble() * 24.0D;
        int x = HubIslandGenerator.CENTER_X + (int) Math.round(Math.cos(angle) * radius);
        int z = HubIslandGenerator.CENTER_Z + (int) Math.round(Math.sin(angle) * radius);
        BlockPos[] tries = new BlockPos[ATTEMPTS + 1];
        for (int i = 0; i < ATTEMPTS; i++) {
            tries[i] = new BlockPos(x + random.nextInt(13) - 6, HubIslandGenerator.TOP_Y + 1, z + random.nextInt(13) - 6);
        }
        tries[ATTEMPTS] = new BlockPos(
                HubIslandGenerator.CENTER_X + (int) Math.round(Math.cos(baseAngle) * 80.0D),
                HubIslandGenerator.TOP_Y + 1,
                HubIslandGenerator.CENTER_Z + (int) Math.round(Math.sin(baseAngle) * 80.0D));
        return tries;
    }

    private int allowance;
    private long lastTick = Long.MIN_VALUE;

    boolean ready(ServerLevel level, BlockPos pos, long now) {
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        if (level.getChunkSource().getChunkNow(cx, cz) != null) return true;
        if (lastTick != now) {
            lastTick = now;
            allowance = 2;
        }
        long key = HubDefenseIndex.chunkKey(pos);
        if (allowance > 0 && now >= requests.getOrDefault(key, Long.MIN_VALUE)) {
            TerrainChunkBridge.preload(level, cx, cz);
            requests.put(key, now + 30);
            allowance--;
        }
        return false;
    }

    void prefetch(ServerLevel level, long now) {
        for (BlockPos[] tries : columns) ready(level, tries[0], now);
    }

    BlockPos[] columns(int index) {
        return columns[index];
    }
}
