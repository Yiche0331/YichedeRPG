package com.yichede.yichederrpg.compute;

final class JavaHullConnectivity {
    private JavaHullConnectivity() {}

    static boolean allReachSeeds(int[] xyz, int seedCount) {
        int count = xyz.length / 3;
        if (xyz.length % 3 != 0 || seedCount < 0 || seedCount > count)
            throw new IllegalArgumentException("Expected XYZ triples with a valid seed prefix");
        if (seedCount == count) return true;
        if (seedCount == 0) return false;

        int[] queue = new int[count];
        for (int i = 0; i < seedCount; i++) queue[i] = i * 3;

        // Store only offsets into xyz, not a second copy of the cells. Offset zero
        // belongs to a seed, so it doubles as the empty slot in this sparse index.
        int capacity = 2;
        while (capacity < count - seedCount) capacity <<= 1;
        int[] pending = new int[Math.multiplyExact(capacity, 2)];
        int mask = pending.length - 1;
        for (int i = seedCount * 3; i < xyz.length; i += 3) {
            int slot = hash(xyz[i], xyz[i + 1], xyz[i + 2]) & mask;
            while (pending[slot] != 0) slot = (slot + 1) & mask;
            pending[slot] = i;
        }

        int tail = seedCount;
        for (int head = 0; head < tail; head++) {
            int i = queue[head];
            for (int axis = 0; axis < 3; axis++) {
                for (int step = -1; step <= 1; step += 2) {
                    if (step < 0 ? xyz[i + axis] == Integer.MIN_VALUE : xyz[i + axis] == Integer.MAX_VALUE) continue;
                    int x = xyz[i] + (axis == 0 ? step : 0);
                    int y = xyz[i + 1] + (axis == 1 ? step : 0);
                    int z = xyz[i + 2] + (axis == 2 ? step : 0);
                    int next = take(pending, xyz, x, y, z);
                    if (next == 0) continue;
                    queue[tail++] = next;
                    if (tail == count) return true;
                }
            }
        }
        return false;
    }

    private static int take(int[] pending, int[] xyz, int x, int y, int z) {
        int mask = pending.length - 1;
        int slot = hash(x, y, z) & mask;
        while (pending[slot] != 0) {
            int offset = pending[slot];
            if (offset > 0 && xyz[offset] == x && xyz[offset + 1] == y && xyz[offset + 2] == z) {
                pending[slot] = -1; // Keep the probe chain intact after visiting.
                return offset;
            }
            slot = (slot + 1) & mask;
        }
        return 0;
    }

    private static int hash(int x, int y, int z) {
        int hash = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        return hash ^ (hash >>> 16);
    }
}
