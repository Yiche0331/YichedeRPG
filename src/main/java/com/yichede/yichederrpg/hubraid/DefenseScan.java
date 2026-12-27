package com.yichede.yichederrpg.hubraid;

import net.minecraft.core.BlockPos;
import java.util.function.Consumer;

/** One bounded pass. A missing chunk never counts as an empty section. */
final class DefenseScan {
    static final int RADIUS = 42;
    static final int SECTIONS_PER_TICK = 24;
    static final int READS_PER_TICK = 2048;
    interface Probe {
        /** False if the chunk is unavailable. Callers may schedule a nonblocking load. */
        boolean ready(int cx, int cz);
        boolean mayContain(int sy);
        boolean matches(int x, int y, int z);
    }

    private final int minX, maxX, minZ, maxZ, minY, maxY;
    private int cx, cz, sy, offset;
    private boolean complete;

    DefenseScan(BlockPos center, int baseY) {
        minX = center.getX() - RADIUS;
        maxX = center.getX() + RADIUS;
        minZ = center.getZ() - RADIUS;
        maxZ = center.getZ() + RADIUS;
        minY = baseY - 4;
        maxY = baseY + 36;
        cx = minX >> 4;
        cz = minZ >> 4;
        sy = minY >> 4;
    }

    boolean step(Probe probe, Consumer<BlockPos> found) {
        int reads = 0;
        for (int trial = 0; trial < SECTIONS_PER_TICK && !complete; trial++) {
            if (!probe.ready(cx, cz)) break;
            if (probe.mayContain(sy)) {
                int x0 = Math.max(cx << 4, minX);
                int z0 = Math.max(cz << 4, minZ);
                int y0 = Math.max(sy << 4, minY);
                int w = Math.min((cx << 4) + 15, maxX) - x0 + 1;
                int d = Math.min((cz << 4) + 15, maxZ) - z0 + 1;
                int h = Math.min((sy << 4) + 15, maxY) - y0 + 1;
                while (offset < w * d * h) {
                    if (reads == READS_PER_TICK) return false;
                    int x = x0 + offset % w;
                    int z = z0 + offset / w % d;
                    int y = y0 + offset / (w * d);
                    reads++;
                    offset++;
                    if (probe.matches(x, y, z)) found.accept(new BlockPos(x, y, z));
                }
            }
            offset = 0;
            if (++sy > maxY >> 4) {
                sy = minY >> 4;
                if (++cx > maxX >> 4) {
                    cx = minX >> 4;
                    complete = ++cz > maxZ >> 4;
                }
            }
        }
        return complete;
    }
}
