package com.yichede.yichederrpg.dungeon;

/** One-way square spiral. A reservation is burned even when preparation fails or is cancelled. */
public final class DungeonTerrainLayout {
    public static final int RADIUS = 1024;
    public static final int OUTER_SEARCH = 320;
    public static final int DRAGON_LANDING_X = 118;
    public static final int EDGE_GAP = 2048;
    public static final int CENTER_SPACING = RADIUS * 2 + EDGE_GAP;
    private static final int SAFE_WORLD_LIMIT = 29_000_000;
    private final int searchOffset;
    private final int spacing;
    private long next;
    private final boolean skipOrigin;
    private long allocations;

    record Capacity(long allocated, long total, long remaining) {
        int percent() {
            return total == 0 ? 100 : (int)((total - remaining) * 100 / total);
        }
        boolean exhausted() { return remaining == 0; }
        boolean prefetch() { return percent() < 90; }
        int stage() { return exhausted() ? 100 : percent() >= 95 ? 95 : percent() >= 90 ? 90 : percent() >= 80 ? 80 : 0; }
    }

    /** Minecraft uses inclusive lower and exclusive upper bounds. All ranges below are inclusive grid indices. */
    record Grid(int x0, int z0, int x1, int z1) {
        private static long width(long lo, long hi, long a, long b) {
            return Math.max(0, Math.min(hi, b) - Math.max(lo, a) + 1);
        }

        private long rectangle(long a, long b, long c, long d) {
            return width(x0, x1, a, c) * width(z0, z1, b, d);
        }

        long limit() {
            long r = Math.max(Math.max(Math.abs(x0), Math.abs(x1)), Math.max(Math.abs(z0), Math.abs(z1)));
            return (2 * r + 1) * (2 * r + 1);
        }

        /** Count the intersection with [0,end) in O(1): complete inner square plus four directed segments. */
        long before(long end) {
            if (end <= 0 || x0 > x1 || z0 > z1) return 0;
            long r = (long)Math.floor((Math.sqrt(end) + 1) / 2);
            long inner = 2 * r - 1, n = end - inner * inner, len = 2 * r;
            long count = rectangle(1-r, 1-r, r-1, r-1);
            count += rectangle(r, 1-r, r, Math.min(n, len)-r);
            n -= len;
            count += rectangle(r-Math.min(n, len), r, r-1, r);
            n -= len;
            count += rectangle(-r, r-Math.min(n, len), -r, r-1);
            n -= len;
            return count + rectangle(1-r, -r, Math.min(n, len)-r, -r);
        }
    }

    Grid grid(double minX, double minZ, double maxX, double maxZ) {
        int margin = RADIUS + searchOffset;
        int max = (SAFE_WORLD_LIMIT - margin) / spacing;
        if (!(minX < maxX && minZ < maxZ)) return new Grid(1,1,0,0);
        int x0 = Math.max(-max, (int)Math.ceil((minX + margin) / spacing));
        int z0 = Math.max(-max, (int)Math.ceil((minZ + margin) / spacing));
        int x1 = Math.min(max, (int)Math.ceil((maxX - margin) / spacing) - 1);
        int z1 = Math.min(max, (int)Math.ceil((maxZ - margin) / spacing) - 1);
        return x0 > x1 || z0 > z1 ? new Grid(1,1,0,0) : new Grid(x0,z0,x1,z1);
    }
    Capacity capacity(Grid grid) {
        long total = grid.before(grid.limit());
        return new Capacity(allocations, total - grid.before(skipOrigin ? 1 : 0), total - grid.before(next));
    }

    static final class Exhausted extends IllegalStateException {
        Exhausted() { super("No new dungeon slots inside the safe world border"); }
    }

    Center reserve(Grid grid) {
        long consumed = grid.before(next), limit = grid.limit();
        if (grid.before(limit) == consumed) throw new Exhausted();
        if (grid.before(next + 1) == consumed) {
            // Jump over out-of-border runs, even for a tiny border millions of blocks off centre.
            long left = next + 1, right = limit;
            while (left < right) {
                long mid = (left + right) >>> 1;
                if (grid.before(mid) > consumed) right = mid;
                else left = mid + 1;
            }
            next = left - 1;
        }
        return reserve();
    }


    public record Center(int x, int z) {}

    public DungeonTerrainLayout(int searchOffset, boolean skipOrigin) {
        if (searchOffset < 0 || searchOffset > 1024) throw new IllegalArgumentException("searchOffset");
        this.searchOffset = searchOffset;
        this.spacing = CENTER_SPACING + 2 * searchOffset;
        this.skipOrigin = skipOrigin;
        this.next = skipOrigin ? 1 : 0;
    }

    public Center reserve() {
        Center center = at(next, spacing);
        if ((long) Math.max(Math.abs(center.x()), Math.abs(center.z())) + searchOffset + RADIUS > SAFE_WORLD_LIMIT)
            throw new Exhausted();
        allocations++;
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
