package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.compute.TrialBench;
import com.yichede.yichederrpg.firearm.RustFirearmMath.Hit;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.foreign.SymbolLookup;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.LongSupplier;

/** Benchmarks the mod's tick math after sight selection and the clip-limited candidate loop.
 * Does not simulate level.clip(), entity discovery, spawning or network traffic. */
public final class BallisticsRustTrial {
    private record Profile(float speed, float gravity, int life) {}
    // FirearmItems uses floats, including the ammo multiplier before widening.
    private static final Profile[] PROFILES = {
            new Profile(4.2F, .012F, 34), new Profile(5.2F, .008F, 46), new Profile(4.6F, .010F, 38),
            new Profile(3.7F, .018F, 28), new Profile(4.8F, .010F, 34), new Profile(7F, .004F, 70),
            new Profile(2.4F, .055F, 55), new Profile(5F, .010F, 42), new Profile(5.8F, .006F, 54)
    };
    private record Shot(Vec3 origin, Vec3 target, Profile profile, float ammo) {
        double time(Vec3 offset, RustFirearmMath rust) {
            double horizontal = offset.x * offset.x + offset.z * offset.z;
            double speed = profile.speed * ammo;
            return rust == null ? FirearmBallistics.flightTime(horizontal, offset.y, speed, profile.gravity, profile.life)
                    : rust.flightTime(horizontal, offset.y, speed, profile.gravity, profile.life);
        }

        long direction(RustFirearmMath rust) {
            Vec3 offset = target.subtract(origin);
            double time = time(offset, rust);
            Vec3 direction = (time > 0 ? offset.add(0, FirearmBallistics.drop(time, profile.gravity), 0)
                    : offset).normalize();
            return checksum(direction);
        }
    }

    private record Sweep(List<AABB> boxes, Vec3 start, Vec3 end, double limit) {
        Hit closest(RustFirearmMath rust) {
            if (rust != null) return rust.closest(boxes, start, end, limit);
            // Same order, inflation, strict comparison and initial distance as the two game callers.
            int index = -1;
            double nearest = limit;
            Vec3 point = null;
            for (int i = 0; i < boxes.size(); i++) {
                var hit = FirearmHitGeometry.intersect(boxes.get(i).inflate(.28D), start, end);
                if (hit.isEmpty()) continue;
                double distance = start.distanceToSqr(hit.get());
                if (distance < nearest) {
                    nearest = distance;
                    index = i;
                    point = hit.get();
                }
            }
            return index < 0 ? null : new Hit(index, point);
        }

        void verify(RustFirearmMath rust) {
            Hit expected = closest(null), actual = closest(rust);
            if (!java.util.Objects.equals(expected, actual))
                throw new AssertionError("game hit mismatch " + expected + " vs " + actual + " from " + start + " to " + end);
        }
    }

    public static void run(SymbolLookup symbols) throws Throwable {
        var rust = new RustFirearmMath(symbols);
        Random rng = new Random(1900331);
        checkEdges(rust);
        for (int i = 0; i < 4_096; i++) {
            var shot = shot(rng, i, true);
            var offset = shot.target.subtract(shot.origin);
            if (Double.doubleToRawLongBits(shot.time(offset, null)) != Double.doubleToRawLongBits(shot.time(offset, rust))
                    || shot.direction(null) != shot.direction(rust)) throw new AssertionError("game time " + shot);
            sweep(rng, rng.nextInt(65), i).verify(rust);
        }
        System.out.println("PASS: 4096 game flight times and 4096 candidate sweeps, plus segment edge cases.");
        for (int count : new int[]{1, 64}) {
            Shot[] bank = new Shot[256];
            for (int i = 0; i < bank.length; i++) bank[i] = shot(rng, i, count > 1);
            TrialBench.compare("gun-flight-" + count, count == 1 ? 192 : 2,
                    flights(bank, count, null), flights(bank, count, rust));
        }
        for (int count : new int[]{4, 16, 32, 128}) {
            Sweep[] bank = new Sweep[128];
            for (int i = 0; i < bank.length; i++) {
                bank[i] = sweep(rng, count, i);
                bank[i].verify(rust);
            }
            TrialBench.compare("gun-sweep-" + count, 4096 / count, sweeps(bank, null), sweeps(bank, rust));
        }
    }

    private static LongSupplier flights(Shot[] bank, int count, RustFirearmMath rust) {
        return new LongSupplier() {
            int cursor;
            @Override public long getAsLong() {
                long value = 1;
                for (int i = 0; i < count; i++) value = 31 * value + bank[cursor++ & (bank.length - 1)].direction(rust);
                return value;
            }
        };
    }

    private static LongSupplier sweeps(Sweep[] bank, RustFirearmMath rust) {
        return new LongSupplier() {
            int cursor;
            @Override public long getAsLong() {
                Hit hit = bank[cursor++ & (bank.length - 1)].closest(rust);
                return hit == null ? -1L : 31L * hit.index() + checksum(hit.point());
            }
        };
    }

    private static long checksum(Vec3 point) {
        return (31L * Double.doubleToRawLongBits(point.x) + Double.doubleToRawLongBits(point.y)) * 31L
                + Double.doubleToRawLongBits(point.z);
    }

    private static Shot shot(Random rng, int i, boolean stress) {
        Profile p = PROFILES[i % PROFILES.length];
        float ammo = (i & 1) == 0 ? 1F : 1.08F;
        Vec3 origin = new Vec3(rng.nextDouble(-500, 500), 70, rng.nextDouble(-500, 500));
        double range = stress ? p.speed * ammo * p.life * rng.nextDouble(.55, 1.05) : rng.nextDouble(2, 48);
        double angle = rng.nextDouble() * 2 * Math.PI;
        var target = origin.add(Math.cos(angle) * range, rng.nextDouble(-8, 8), Math.sin(angle) * range);
        return new Shot(origin, target, p, ammo);
    }

    private static Sweep sweep(Random rng, int count, int i) {
        Vec3 start = new Vec3(rng.nextDouble(-1e6, 1e6), rng.nextDouble(-40, 200), rng.nextDouble(-1e6, 1e6));
        boolean sight = (i & 1) == 0;
        double length = sight ? rng.nextDouble(4, 90) : rng.nextDouble(.01, 7);
        Vec3 delta = new Vec3(rng.nextDouble(-1, 1), rng.nextDouble(-.4, .4), rng.nextDouble(-1, 1)).normalize().scale(length);
        Vec3 end = start.add(delta);
        var boxes = new ArrayList<AABB>(count);
        for (int j = 0; j < count; j++) {
            Vec3 p = start.add(delta.scale(rng.nextDouble())).add(rng.nextDouble(-1, 1),
                    rng.nextDouble(-1.8, .45), rng.nextDouble(-1, 1));
            boxes.add(new AABB(p.x - .3, p.y, p.z - .3, p.x + .3, p.y + 1.8, p.z + .3));
        }
        return new Sweep(boxes, start, end, sight ? start.distanceToSqr(end) : Double.MAX_VALUE);
    }

    private static void checkEdges(RustFirearmMath rust) {
        var box = new AABB(.28, .28, .28, .72, .72, .72);
        var near = new Vec3(-1, .5, .5);
        var far = new Vec3(2, .5, .5);
        var low = new Vec3(0, .5, .5);
        var high = new Vec3(1, .5, .5);
        for (Vec3 start : List.of(near, far, low, high, new Vec3(.5, .5, .5),
                new Vec3(-1, -1e-7, .5), new Vec3(-1, -9.99e-8, .5), new Vec3(-5e-8, .5, .5))) {
            for (Vec3 end : List.of(start, near, far, low, high, new Vec3(5e-8, .5, .5))) {
                for (double limit : new double[]{Double.MAX_VALUE, start.distanceToSqr(end), 1.0, 0.0})
                    new Sweep(List.of(box, box), start, end, limit).verify(rust);
            }
        }
        new Sweep(java.util.Collections.nCopies(RustFirearmMath.MAX_BOXES, box), near, far, Double.MAX_VALUE).verify(rust);
        for (int life : new int[]{0, 1, 70}) for (double speed : new double[]{0, 4.2}) {
            double expected = FirearmBallistics.flightTime(1, 0, speed, .012, life);
            if (expected != rust.flightTime(1, 0, speed, .012, life)) throw new AssertionError("invalid/short game lifetime");
        }
    }
}
