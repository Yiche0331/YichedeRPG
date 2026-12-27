package com.yichede.yichederrpg.compute;

import java.util.Arrays;

/** Direct-index BFS for bounded hulls. Only unvisited non-seed cells are marked. */
final class GridHullConnectivity implements HullConnectivity {
    static final GridHullConnectivity INSTANCE = new GridHullConnectivity();
    private static final int MAX_CELLS = 32_768;
    private static final int MAX_VOLUME = 4_194_304;
    private static final int RETAINED_VOLUME = 1 << 20;
    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    private GridHullConnectivity() {}

    @Override
    public boolean allReachSeeds(int[] xyz, int seedCount) {
        int count = xyz.length / 3;
        if (xyz.length % 3 != 0 || seedCount < 0 || seedCount > count)
            throw new IllegalArgumentException("Expected XYZ triples with a valid seed prefix");
        if (seedCount == count) return true;
        if (seedCount == 0) return false;
        if (count > MAX_CELLS) return JavaHullConnectivity.allReachSeeds(xyz, seedCount);

        int minX = xyz[0], maxX = minX;
        int minY = xyz[1], maxY = minY;
        int minZ = xyz[2], maxZ = minZ;
        for (int i = 3; i < xyz.length; i += 3) {
            minX = Math.min(minX, xyz[i]);
            maxX = Math.max(maxX, xyz[i]);
            minY = Math.min(minY, xyz[i + 1]);
            maxY = Math.max(maxY, xyz[i + 1]);
            minZ = Math.min(minZ, xyz[i + 2]);
            maxZ = Math.max(maxZ, xyz[i + 2]);
        }

        // Inclusive spans plus a zero border on all six faces. Bound each product
        // before multiplying: even two full signed-coordinate spans overflow long.
        long width = (long) maxX - minX + 3;
        long depth = (long) maxZ - minZ + 3;
        long height = (long) maxY - minY + 3;
        if (width > MAX_VOLUME / depth || width * depth > MAX_VOLUME / height)
            return JavaHullConnectivity.allReachSeeds(xyz, seedCount);

        int row = (int) width;
        int layer = (int) (width * depth);
        Scratch scratch = SCRATCH.get();
        byte[] pending = scratch.grid((int) (layer * height));
        int[] queue = scratch.queue(count);
        for (int i = 0, cell = 0; i < xyz.length; i += 3, cell++) {
            int index = (xyz[i] - minX + 1)
                    + (xyz[i + 2] - minZ + 1) * row
                    + (xyz[i + 1] - minY + 1) * layer;
            if (cell < seedCount) queue[cell] = index;
            else pending[index] = 1;
        }

        int tail = seedCount;
        for (int head = 0; head < tail; head++) {
            int cell = queue[head];
            tail = visit(pending, queue, tail, cell - 1);
            tail = visit(pending, queue, tail, cell + 1);
            tail = visit(pending, queue, tail, cell - row);
            tail = visit(pending, queue, tail, cell + row);
            tail = visit(pending, queue, tail, cell - layer);
            tail = visit(pending, queue, tail, cell + layer);
            if (tail == count) return true;
        }
        return false;
    }

    private static int visit(byte[] pending, int[] queue, int tail, int index) {
        if (pending[index] != 0) {
            pending[index] = 0;
            queue[tail++] = index;
        }
        return tail;
    }

    private static final class Scratch {
        private byte[] grid = new byte[0];
        private int[] queue = new int[0];

        byte[] grid(int volume) {
            // Do not pin a multi-megabyte array after an unusually wide refit.
            if (volume > RETAINED_VOLUME) return new byte[volume];
            if (grid.length < volume) grid = new byte[Math.min(RETAINED_VOLUME, Math.max(volume, grid.length * 2))];
            else Arrays.fill(grid, 0, volume, (byte) 0);
            return grid;
        }

        int[] queue(int count) {
            if (queue.length < count) queue = new int[Math.min(MAX_CELLS, Math.max(count, queue.length * 2))];
            return queue;
        }
    }
}
