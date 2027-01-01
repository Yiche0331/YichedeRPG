package com.yichede.yichederrpg.chaos;

import net.minecraft.core.BlockPos;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Relative positions shared by the orchard clearance check and actual placement. Never used for wild trees. */
final class ChaosOrchard {
    enum Part { TRUNK, LIMB_X, LIMB_Z, ROOT_X, ROOT_Z, LEAF, FRUIT_SPACE }
    // Same as the original 17 x 17 crown after trimming the corners and the 3 x 3 trunk.
    private static final int FRUIT_CAPACITY = 240;
    static final Map<BlockPos, Part> SHAPE = build();
    static final List<BlockPos> FRUIT_SITES = SHAPE.keySet().stream()
            .filter(pos -> SHAPE.get(pos) == Part.FRUIT_SPACE).toList();

    private ChaosOrchard() {}

    private static Map<BlockPos, Part> build() {
        var tree = new LinkedHashMap<BlockPos, Part>();
        // Keep the forward recess clear. Even after growth the heart can be touched from the aisle.
        for (int s : new int[]{-1, 1}) {
            path(tree, Part.ROOT_X, 0,0,-1, s,0,-1, s*2,0,-1, s*3,0,-1);
            path(tree, Part.ROOT_Z, s,0,0, s,0,1, s*2,0,1, s*2,0,2);
            path(tree, Part.ROOT_Z, s,0,-1, s,0,-2);
            path(tree, Part.TRUNK, s,0,0, s,2,0);
        }
        path(tree, Part.TRUNK, 0,0,-1, 0,5,-1, -1,5,-1, -1,8,-1, -1,8,0, -1,10,0, 0,10,0, 0,12,0);
        path(tree, Part.TRUNK, 0,1,0, 0,3,0, -1,3,0, -1,6,0);
        path(tree, Part.TRUNK, 1,0,-1, 1,3,-1);
        path(tree, Part.TRUNK, -1,0,1, -1,1,1);
        path(tree, Part.TRUNK, 1,0,1, 1,2,1);
        path(tree, Part.LIMB_X, -1,3,0, -2,3,0, -2,4,0, -3,4,0, -3,5,0,
                -4,5,0, -4,5,-1, -4,6,-1, -5,6,-1, -5,8,-1);
        path(tree, Part.LIMB_X, 1,2,0, 1,4,0, 2,4,0, 2,5,0, 3,5,0, 3,6,0, 3,6,1, 4,6,1, 4,8,1, 5,8,1);
        path(tree, Part.LIMB_Z, -1,5,0, -1,5,1, -1,6,1, -2,6,1, -2,6,2, -2,7,2, -2,7,4, -2,8,4);
        path(tree, Part.LIMB_Z, 0,4,-1, 0,4,-2, 0,5,-2, 1,5,-2, 1,6,-2, 1,6,-3,
                2,6,-3, 2,7,-3, 2,7,-5, 2,9,-5);
        path(tree, Part.LIMB_X, -1,8,0, 1,8,0, 1,9,0, 2,9,0, 2,10,0, 3,10,0, 3,11,0);
        path(tree, Part.LIMB_X, -1,9,0, -2,9,0, -2,10,0, -3,10,0, -3,11,0);

        // Lower boughs bear fruit. Small gaps separate them from the wind-swept upper tiers.
        bough(tree, -5, 8, -1, 2, 3, 2, 1);
        bough(tree, 5, 8, 1, 2, 3, 3, 1);
        bough(tree, -2, 8, 5, 2, 3, 1);
        bough(tree, 2, 8, -5, 2, 3, 2);
        bough(tree, -3, 10, -2, 2, 3, 2);
        bough(tree, 3, 11, 0, 2, 3, 2);
        bough(tree, 0, 11, 2, 2, 2, 1);
        bough(tree, 0, 12, 0, 2, 3, 2);
        bough(tree, -5, 7, -3, 1, 2);
        bough(tree, -7, 7, 0, 1, 1);
        bough(tree, 6, 7, 3, 1, 1);
        bough(tree, -3, 7, 6, 1, 1);
        bough(tree, -6, 9, 4, 1, 2, 2, 1);
        bough(tree, 6, 8, -4, 1, 2, 2);
        bough(tree, -3, 10, -6, 2, 2, 1);
        bough(tree, 3, 9, 6, 1, 2, 1);

        // Use exposed undersides at several heights. Prefer low fruit with clear space below.
        var sites = tree.keySet().stream().filter(p -> tree.get(p) == Part.LEAF)
                .map(BlockPos::below).filter(p -> !tree.containsKey(p))
                .sorted(Comparator.comparingInt(p -> p.getY() + (tree.containsKey(p.below()) ? 8 : 0)))
                .limit(FRUIT_CAPACITY).toList();
        sites.forEach(p -> tree.put(p, Part.FRUIT_SPACE));
        return java.util.Collections.unmodifiableMap(tree);
    }

    private static void bough(Map<BlockPos, Part> tree, int x, int y, int z, int... layers) {
        for (int i = 0; i < layers.length; i++) {
            int r = layers[i];
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    int px = x + a, pz = z + b;
                    int jitter = Math.floorMod(px * 73 + pz * 19 + (y + i) * 37, 5);
                    if (a*a + b*b > r*r + jitter - 1 || Math.abs(px) > 8 || Math.abs(pz) > 8) continue;
                    tree.putIfAbsent(new BlockPos(px, y + i, pz), Part.LEAF);
                }
            }
        }
    }

    private static void path(Map<BlockPos, Part> tree, Part kind, int... points) {
        BlockPos p = new BlockPos(points[0], points[1], points[2]);
        tree.put(p, kind);
        for (int i = 3; i < points.length; i += 3) {
            int x = points[i], y = points[i + 1], z = points[i + 2];
            int dx = Integer.compare(x, p.getX()), dy = Integer.compare(y, p.getY()), dz = Integer.compare(z, p.getZ());
            if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) throw new IllegalArgumentException("Bent grove segment");
            Part axis = dy != 0 ? Part.TRUNK : kind == Part.TRUNK ? kind
                    : kind == Part.ROOT_X || kind == Part.ROOT_Z ? (dx != 0 ? Part.ROOT_X : Part.ROOT_Z)
                    : (dx != 0 ? Part.LIMB_X : Part.LIMB_Z);
            do {
                p = p.offset(dx, dy, dz);
                tree.put(p, axis);
            } while (p.getX() != x || p.getY() != y || p.getZ() != z);
        }
    }
}
