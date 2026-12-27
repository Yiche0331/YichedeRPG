package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.DungeonSavedData.InstanceInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.RADIUS;

/** Same shape for movement, skill destinations, pearls and edits. No world reads. */
final class DungeonLimits {
    static final int DEBUG_RADIUS = RADIUS + 128;
    static final int MIN_Y = -65, MAX_Y = 320;
    private DungeonLimits() {}

    static boolean inside(InstanceInfo info, double x, double y, double z, boolean debug) {
        double dx = x - info.centerX(), dz = z - info.centerZ();
        if (debug) return dx * dx + dz * dz <= DEBUG_RADIUS * DEBUG_RADIUS;
        if (!(dx * dx + dz * dz <= RADIUS * RADIUS && y >= MIN_Y && y <= MAX_Y)) return false;
        return switch (info.typeId()) {
            case "herb_realm" -> HerbRealmDungeon.inEnvelope(dx, y, dz, info.bossSpawned());
            case "ancient_cave" -> AncientCaveArenaLayout.inEnvelope(dx, y, dz);
            default -> true;
        };
    }

    static boolean contains(InstanceInfo info, AABB box) {
        // Four corners are sufficient for the circular field. The two built arenas have
        // narrower passages and, in the herb realm, a second area across an unbuilt gap.
        double z0 = box.minZ - info.centerZ(), z1 = box.maxZ - info.centerZ();
        if ("herb_realm".equals(info.typeId())) {
            if (z0 < 130 && z1 >= 130) return false;
            if (z0 < 16 && z1 > 6 && !fitsPassage(info, box, 4.5)) return false;
        } else if ("ancient_cave".equals(info.typeId())
                && z0 < 15 && z1 > 6 && !fitsPassage(info, box, 2.5)) return false;
        return inside(info, box.minX, box.minY, box.minZ, false)
                && inside(info, box.minX, box.maxY, box.maxZ, false)
                && inside(info, box.maxX, box.minY, box.maxZ, false)
                && inside(info, box.maxX, box.maxY, box.minZ, false);
    }

    private static boolean fitsPassage(InstanceInfo info, AABB box, double halfWidth) {
        return box.minX >= info.centerX() + .5 - halfWidth && box.maxX <= info.centerX() + .5 + halfWidth;
    }

    private static double farthestSquared(InstanceInfo info, AABB box) {
        double x = Math.max(Math.abs(box.minX - info.centerX()), Math.abs(box.maxX - info.centerX()));
        double z = Math.max(Math.abs(box.minZ - info.centerZ()), Math.abs(box.maxZ - info.centerZ()));
        return x * x + z * z;
    }

    static boolean allowsMotion(InstanceInfo info, AABB before, AABB after) {
        if (contains(info, after)) {
            // The disconnected herb garden is only accessible through its portal.
            return !"herb_realm".equals(info.typeId())
                    || (before.minZ < info.centerZ() + 130) == (after.minZ < info.centerZ() + 130);
        }
        // Radial recovery is valid only for a hull already beyond a circular boundary;
        // moving closer to the entry isn't enough to cross a hand-built wall.
        if ("herb_realm".equals(info.typeId()) || "ancient_cave".equals(info.typeId())) return false;
        double old = farthestSquared(info, before);
        return old > RADIUS * RADIUS && farthestSquared(info, after) < old;
    }

    // Collision response preserves vertical descent and allows an already protruding hull to return.
    static Vec3 clipShip(InstanceInfo info, AABB box, Vec3 requested) {
        double y = Math.clamp(requested.y, Math.min(0, MIN_Y - box.minY), Math.max(0, MAX_Y - box.maxY));
        AABB next = box.move(requested.x, y, requested.z);
        if (allowsMotion(info, box, next))
            return y == requested.y ? requested : new Vec3(requested.x, y, requested.z);
        return y != 0 && allowsMotion(info, box, box.move(0, y, 0)) ? new Vec3(0, y, 0) : Vec3.ZERO;
    }
}
