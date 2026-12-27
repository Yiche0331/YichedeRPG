package com.yichede.yichederrpg.dungeon;

import net.minecraft.world.phys.Vec3;

/** Coordinates stay local until a final double-precision translation. Never sample the world origin. */
final class DragonNavigation {
    static final int COUNT = 24;
    static final double COMBAT_RADIUS = 136;
    private final Vec3[] nodes = new Vec3[COUNT];
    final Vec3 altar;

    DragonNavigation(DragonArena arena) {
        altar = new Vec3(arena.x() + .5, DragonArena.LANDING, arena.z() + .5);
        for (int i = 0; i < COUNT; i++) {
            int first = i < 12 ? 0 : i < 20 ? 12 : 20;
            int size = first == 0 ? 12 : first == 12 ? 8 : 4;
            double a = (i - first) * (Math.PI * 2 / size);
            int r = first == 0 ? 60 : first == 12 ? 40 : 20;
            int x = (int)Math.round(r * Math.cos(a)), z = (int)Math.round(r * Math.sin(a));
            int y = first == 0 ? 83 : first == 12 ? 89 : 77;
            for (var p : arena.spires()) {
                int dx = p.x() - arena.x() - x, dz = p.z() - arena.z() - z;
                int safe = p.radius() + 8;
                if (dx * dx + dz * dz <= safe * safe) y = Math.max(y, p.top() + 12);
            }
            nodes[i] = altar.add(x, y - DragonArena.LANDING, z);
        }
    }
    Vec3 node(int i) { return nodes[i]; }

    boolean inside(Vec3 pos) {
        double x = pos.x - altar.x, z = pos.z - altar.z;
        return x * x + z * z <= COMBAT_RADIUS * COMBAT_RADIUS && pos.y >= 24 && pos.y <= 175;
    }
    int closest(Vec3 from, int first, int count) {
        int index = first;
        double best = Double.POSITIVE_INFINITY;
        for (int i = first; i < first + count; i++) {
            double d = nodes[i].distanceToSqr(from);
            if (d < best) { best = d; index = i; }
        }
        return index;
    }
    int next(int current, boolean clockwise, boolean crystals) {
        int count = crystals ? 12 : 8, first = crystals ? 0 : 12;
        return first + Math.floorMod(current - first + (clockwise ? 1 : -1), count);
    }
    Vec3 approach(Vec3 player) {
        return opposite(player.x - altar.x, player.z - altar.z);
    }
    Vec3 opposite(double dx, double dz) {
        double r = Math.hypot(dx, dz);
        Vec3 aim = r < 1.0e-6 ? node(12) : altar.add(-40 * dx / r, 26, -40 * dz / r);
        return node(closest(aim, 12, 8));
    }
    Vec3 inner(Vec3 from) { return node(closest(from, 20, 4)); }
    Vec3 returnPoint(Vec3 from) {
        Vec3 next = node(closest(from, 0, 12));
        return new Vec3(next.x, Math.max(112, next.y), next.z);
    }
}
