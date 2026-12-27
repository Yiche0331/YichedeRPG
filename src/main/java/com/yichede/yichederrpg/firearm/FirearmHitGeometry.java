package com.yichede.yichederrpg.firearm;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;
import java.util.function.Predicate;

public final class FirearmHitGeometry {
    private FirearmHitGeometry() {}

    public static Optional<Vec3> intersect(AABB box, Vec3 start, Vec3 end) {
        return box.contains(start) ? Optional.of(start) : box.clip(start, end);
    }

    public static Vec3 retract(Vec3 eye, Vec3 desired, Vec3 look, Vec3 sightTarget) {
        double forward = desired.subtract(eye).dot(look);
        if (forward <= 1.0E-6) return eye;
        double free = Math.max(0.0, sightTarget.subtract(eye).dot(look) - 0.08);
        return eye.add(desired.subtract(eye).scale(Math.min(1.0, free / forward)));
    }

    /** Nine bounded collision-shape rays: full cover is zero; partial cover attenuates. */
    public static float exposure(AABB box, Predicate<Vec3> unobstructed) {
        int visible = 0;
        for (double height : new double[]{0.2, 0.5, 0.8}) {
            for (double side : new double[]{0.2, 0.5, 0.8}) {
                Vec3 sample = new Vec3(box.minX + (box.maxX - box.minX) * side,
                        box.minY + (box.maxY - box.minY) * height,
                        box.minZ + (box.maxZ - box.minZ) * (1.0 - side));
                if (unobstructed.test(sample)) visible++;
            }
        }
        return visible / 9.0F;
    }
}
