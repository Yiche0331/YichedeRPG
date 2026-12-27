package com.yichede.yichederrpg.dungeon;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.*;

/** Geometry only. Generation workers must never consult the mutable instance/session registry. */
final class DungeonBounds {
    static final int TRANSITION = RADIUS - 64;
    static final int BLEND_END = TRANSITION + 16;
    static final int WARNING = RADIUS - 32;
    static final int DANGER = RADIUS - 8;
    static final int VISUAL_LIMIT = RADIUS + 32;
    private static final int OUTER_SPACING = CENTER_SPACING + 2 * OUTER_SEARCH;

    enum Theme implements StringRepresentable {
        PLAINS, DESERT, ICE, NETHER, RIFT, END, END_OUTER;

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    enum Band { INTERIOR, CROSSING, RIM, VOID }

    // Use the middle of each block column against the same integer anchor as the player limit.
    record Frame(int x, int z) {
        double distance(int blockX, int blockZ) {
            double dx = blockX + 0.5 - x, dz = blockZ + 0.5 - z;
            return Math.sqrt(dx * dx + dz * dz);
        }

        Band band(ChunkPos pos) {
            double dx = Math.abs((double) pos.getMinBlockX() + 8 - x);
            double dz = Math.abs((double) pos.getMinBlockZ() + 8 - z);
            double nx = Math.max(0, dx - 7.5), nz = Math.max(0, dz - 7.5);
            double near = nx * nx + nz * nz;
            if (near > VISUAL_LIMIT * VISUAL_LIMIT) return Band.VOID;
            if (near >= BLEND_END * BLEND_END) return Band.RIM;
            double fx = dx + 7.5, fz = dz + 7.5;
            return fx * fx + fz * fz < TRANSITION * TRANSITION ? Band.INTERIOR : Band.CROSSING;
        }
    }

    private final Theme theme;
    private final Map<Long, Frame> islands = new ConcurrentHashMap<>();

    DungeonBounds(Theme theme) { this.theme = theme; }

    static int nearest(int coordinate, int spacing) {
        return Math.floorDiv(coordinate + spacing / 2, spacing) * spacing;
    }

    Frame at(int x, int z) {
        if (theme != Theme.END_OUTER)
            return new Frame(nearest(x, CENTER_SPACING), nearest(z, CENTER_SPACING));
        int baseX = nearest(x, OUTER_SPACING), baseZ = nearest(z, OUTER_SPACING);
        Frame selected = islands.get(ChunkPos.pack(baseX, baseZ));
        // Until selection the only requests are the guarded ±320 landing probes, deep inside
        // both the reserved and final circles. Publish the final center before entry preload.
        return selected != null ? selected : new Frame(baseX, baseZ);
    }

    Band band(ChunkPos pos) {
        return at(pos.getMinBlockX(), pos.getMinBlockZ()).band(pos);
    }

    void anchorIsland(int x, int z) {
        int gridX = nearest(x, OUTER_SPACING), gridZ = nearest(z, OUTER_SPACING);
        if (theme != Theme.END_OUTER || Math.abs(x - gridX) > OUTER_SEARCH || Math.abs(z - gridZ) > OUTER_SEARCH
                || (gridX == 0 && gridZ == 0)) throw new IllegalArgumentException("Invalid outer island anchor");
        Frame anchor = new Frame(x, z);
        Frame old = islands.putIfAbsent(ChunkPos.pack(gridX, gridZ), anchor);
        if (old != null && !old.equals(anchor)) throw new IllegalStateException("Cannot move an existing island");
    }
}
