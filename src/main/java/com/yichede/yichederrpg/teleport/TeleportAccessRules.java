package com.yichede.yichederrpg.teleport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Pure, bounded rules shared by the authoritative interaction and offline regressions. */
public final class TeleportAccessRules {
    public static final int SESSION_TICKS = 20 * 60 * 10;
    public static final int LANDING_RADIUS = 4;
    private TeleportAccessRules() {}

    public static boolean sessionValid(boolean sameDimension, BlockPos opened, BlockPos requested,
            double distanceSquared, long openedTick, long now) {
        return sameDimension && opened.equals(requested) && Double.isFinite(distanceSquared)
                && distanceSquared >= 0 && distanceSquared <= 64.0 && now >= openedTick
                && now - openedTick <= SESSION_TICKS;
    }
    public static List<BlockPos> landingCandidates(BlockPos array, Direction facing) {
        BlockPos preferred = array.relative(facing, 2);
        List<BlockPos> candidates = new ArrayList<>();
        for (int dy : new int[]{0, 1, -1, 2, -2}) {
            for (int x = -LANDING_RADIUS; x <= LANDING_RADIUS; x++) {
                for (int z = -LANDING_RADIUS; z <= LANDING_RADIUS; z++) {
                    // The array occupies its 3x3 footprint; never land in its invisible parts.
                    if (Math.abs(x) <= 1 && Math.abs(z) <= 1) continue;
                    candidates.add(array.offset(x, dy, z));
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(pos -> pos.distSqr(preferred)));
        return List.copyOf(candidates);
    }
}
