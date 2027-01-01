package com.yichede.yichederrpg.hubraid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Compare actual bounded cursor against an exhaustive reference, including negative section edges. */
public final class DefenseScanTest {
    public static void run(HolderLookup.Provider provider) {
        checkTurretBuckets();
        checkSpawnPlan();
        for (int x : new int[]{0, -17, 31}) {
            var center = new BlockPos(x, 72, x - 34);
            for (int mode = 0; mode < 3; mode++) compare(center, mode);
        }
        var data = HubRaidSavedData.load(new CompoundTag(), provider);
        if (!data.pendingRaidReason.isEmpty()) throw new AssertionError("legacy save invented a warning");
        data.pendingRaidReason = "聚靈池升級";
        data.pendingRaidForced = true;
        var tag = data.save(new CompoundTag(), provider);
        var restored = HubRaidSavedData.load(tag, provider);
        if (!restored.pendingRaidReason.equals(data.pendingRaidReason) || !restored.pendingRaidForced
                || restored.active || restored.warning || restored.warningEndTick > 0) {
            throw new AssertionError("pending raid/timer changed across restart");
        }
        restored.resetRaidState();
        if (!restored.pendingRaidReason.isEmpty() || restored.pendingRaidForced) throw new AssertionError("stale pending raid");
        tag.putBoolean("Active", true);
        if (!HubRaidSavedData.load(tag, provider).pendingRaidReason.isEmpty())
            throw new AssertionError("active raid must not be queued twice");
        System.out.println("PASS: hub defense cursor, cold chunks, bounded empty/partial/dense scans and persisted pending warning.");
    }

    private static void checkTurretBuckets() {
        for (int x : new int[]{-33, -32, -17, -16, -1, 0, 15, 16, 32}) {
            for (int z : new int[]{-65, -64, -1, 0, 15, 16}) {
                var pos = new BlockPos(x, 65, z);
                long key = HubDefenseIndex.chunkKey(pos);
                double edge = (x >> 4) * 16.0;
                if (!HubDefenseIndex.intersects(key, Vec3.atCenterOf(pos).add(0, 0, -36), 36 * 36)
                        || !HubDefenseIndex.intersects(key, new Vec3(edge + 15.5 + 36, 90, z + .5), 36 * 36)
                        || HubDefenseIndex.intersects(key, new Vec3(edge + 15.5 + 36.01, 65, z + .5), 36 * 36)) {
                    throw new AssertionError("turret candidate range " + pos);
                }
            }
        }
    }

    private static void checkSpawnPlan() {
        for (int direction = 0; direction < 4; direction++) {
            var plan = new RaidSpawnPlan(4, direction, 20, true, new Random(43L));
            for (int i = 0; i <= plan.count; i++) {
                BlockPos[] attempts = plan.columns(i);
                if (attempts != plan.columns(i) || attempts.length != 19) throw new AssertionError("spawn reroll");
                for (int j = 0; j < attempts.length; j++) {
                    var pos = attempts[j];
                    int along = switch (direction) {
                        case 0 -> pos.getX();
                        case 1 -> pos.getZ();
                        case 2 -> -pos.getX();
                        default -> -pos.getZ();
                    };
                    double radius = Math.hypot(pos.getX(), pos.getZ());
                    if (pos.getY() != 65 || along < 80 || radius > 126 || (j == 18 && radius != 80))
                        throw new AssertionError("raid spawn direction/radius " + direction + " " + pos);
                }
            }
        }
    }

    private static boolean possible(int mode, int cx, int sy, int cz) {
        return mode == 2 || (mode == 1 && ((cx ^ sy ^ cz) & 3) == 0);
    }

    private static boolean device(int x, int y, int z) {
        return (x * 71 + y * 37 + z * 13) % 193 == 0;
    }

    private static void compare(BlockPos center, int mode) {
        var expected = new HashSet<BlockPos>();
        int reads = 0;
        for (int x = center.getX() - 42; x <= center.getX() + 42; x++)
            for (int z = center.getZ() - 42; z <= center.getZ() + 42; z++)
                for (int y = 60; y <= 100; y++) {
                    if (!possible(mode, x >> 4, y >> 4, z >> 4)) continue;
                    reads++;
                    if (device(x, y, z)) expected.add(new BlockPos(x, y, z));
                }
        var cursor = new DefenseScan(center, 64);
        var probe = new DefenseScan.Probe() {
            int probes, reads, total, cx, cz, sy, calls;
            public boolean ready(int x, int z) {
                cx = x; cz = z;
                probes++;
                return calls++ % 17 != 0;
            }
            public boolean mayContain(int y) {
                sy = y;
                return possible(mode, cx, sy, cz);
            }
            public boolean matches(int x, int y, int z) {
                if ((x >> 4) != cx || (z >> 4) != cz || (y >> 4) != sy)
                    throw new AssertionError("read outside selected section");
                reads++; total++;
                return device(x, y, z);
            }
        };
        Set<BlockPos> found = new HashSet<>();
        for (int tick = 0; tick < 1000; tick++) {
            probe.reads = probe.probes = 0;
            boolean done = cursor.step(probe, p -> {
                if (!found.add(p)) throw new AssertionError("repeat match " + p);
            });
            if (probe.reads > DefenseScan.READS_PER_TICK || probe.probes > DefenseScan.SECTIONS_PER_TICK)
                throw new AssertionError("defense budget exceeded");
            if (done) {
                if (probe.total != reads || !expected.equals(found)) throw new AssertionError("incomplete pass");
                return;
            }
        }
        throw new AssertionError("stalled after transient unavailability");
    }
}
