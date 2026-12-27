package com.yichede.yichederrpg.dungeon;

/** One-way square spiral. A reservation is burned even when preparation fails or is cancelled. */
public final class DungeonTerrainLayout {
    public static final int RADIUS = 1024;
    public static final int EDGE_GAP = 2048;
    public static final int CENTER_SPACING = RADIUS * 2 + EDGE_GAP;
    private static final int SAFE_WORLD_LIMIT = 29_000_000;
    private final int searchOffset;
    private final int spacing;
    private long next;

    public record Center(int x, int z) {}

    public DungeonTerrainLayout(int searchOffset, boolean skipOrigin) {
        if (searchOffset < 0 || searchOffset > 1024) throw new IllegalArgumentException("searchOffset");
        this.searchOffset = searchOffset;
        this.spacing = CENTER_SPACING + 2 * searchOffset;
        this.next = skipOrigin ? 1 : 0;
    }

    public Center reserve() {
        Center center = at(next, spacing);
        if ((long) Math.max(Math.abs(center.x()), Math.abs(center.z())) + searchOffset + RADIUS > SAFE_WORLD_LIMIT)
            throw new IllegalStateException("Dungeon coordinate space exhausted; restart after successful terrain cleanup");
        next++;
        return center;
    }

    public long reservedCount() { return next; }

    public static Center at(long index, int spacing) {
        if (index < 0 || index > 1_000_000_000L || spacing < CENTER_SPACING || spacing > 8192)
            throw new IllegalArgumentException("Invalid dungeon grid index/spacing");
        if (index == 0) return new Center(0, 0);
        long ring = (long) Math.ceil((Math.sqrt(index + 1.0) - 1.0) / 2.0);
        long edge = ring * 2;
        long end = (edge + 1) * (edge + 1) - 1;
        long offset = end - index;
        long x, z;
        if (offset < edge) { x = ring - offset; z = -ring; }
        else if (offset < edge * 2) { x = -ring; z = -ring + offset - edge; }
        else if (offset < edge * 3) { x = -ring + offset - edge * 2; z = ring; }
        else { x = ring; z = ring - (offset - edge * 3); }
        return new Center(Math.toIntExact(x * spacing), Math.toIntExact(z * spacing));
    }
}
