package com.yichede.yichederrpg.compute;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

/** Backend contract test; deliberately has no Minecraft or loader dependencies. */
public final class HullConnectivityTest {
    public static void main(String[] args) {
        HullConnectivity.prepare();
        verify(JavaHullConnectivity::allReachSeeds);
        verify(GridHullConnectivity.INSTANCE);
        verify(HullConnectivity.DEFAULT);
        if (System.getProperty("test.hull.native") != null) {
            boolean active = HullConnectivity.DEFAULT instanceof AdaptiveHullConnectivity;
            if (active != Boolean.getBoolean("test.hull.native")) throw new AssertionError("wrong packaged backend");
            if (!HullConnectivity.class.getResource("HullConnectivity.class").getProtocol().equals("jar"))
                throw new AssertionError("smoke test must use the built jar");
            System.out.println("PASS: packaged backend " + (active ? "Rust + Java" : "Java"));
        }
        checkFallback();
        if (args.length != 0) {
            verify(new RustHullConnectivity(java.nio.file.Path.of(args[0])));
            System.out.println("PASS: Rust via FFM vs independent oracle");
        }
        System.out.println("PASS: hull connectivity batches, 32768 cells and 1500 reference comparisons (offline).");
    }

    private static void checkFallback() {
        int[] calls = {0};
        var broken = new AdaptiveHullConnectivity((xyz, seeds) -> {
            calls[0]++;
            throw new UnsatisfiedLinkError("intentional offline failure");
        });
        check(broken, new int[]{0,0,0, 0,0,1}, 1, true);
        if (calls[0] != 0) throw new AssertionError("tiny batch called native code");
        int[] line = new int[8192 * 3];
        for (int i = 0; i < line.length; i += 3) line[i] = i / 3;
        check(broken, line, 1, true);
        line[0] = -1;
        check(broken, line, 1, false);
        if (calls[0] != 1) throw new AssertionError("failed backend was not retired");
    }

    static void verify(HullConnectivity backend) {
        check(backend, new int[0], 0, true);
        check(backend, new int[]{0, 0, 0}, 0, false);
        check(backend, new int[]{0, 0, 0}, 1, true);
        check(backend, new int[]{0, 0, 0, 1, 1, 0}, 1, false);
        check(backend, new int[]{0, 0, 0, 2, 0, 0}, 1, false);
        int[] islands = {-10, 2, 9, 10, 2, 9, 11, 2, 9, -10, 1, 9, -10, 1, 8};
        check(backend, islands, 1, false);
        check(backend, islands, 2, true);
        check(backend, new int[]{0, 0, 0, 0, 4096, 0}, 1, false);
        check(backend, new int[]{Integer.MAX_VALUE,0,0,Integer.MIN_VALUE,0,0}, 1, false);
        check(backend, new int[]{0,0,Integer.MIN_VALUE,0,0,Integer.MIN_VALUE + 1}, 1, true);
        check(backend, new int[]{0,0,0,192,80,192}, 1, false);
        check(backend, new int[]{0,0,0,1000000,1000000,1000000}, 1, false);
        invalid(backend, new int[]{1, 2}, 0);
        invalid(backend, new int[3], -1);
        invalid(backend, new int[3], 2);

        int[] cube = new int[32 * 32 * 32 * 3];
        int at = 0;
        for (int x = -16; x < 16; x++) for (int y = -16; y < 16; y++) for (int z = -16; z < 16; z++) {
            cube[at++] = x;
            cube[at++] = y;
            cube[at++] = z;
        }
        check(backend, cube, 1, true);
        cube[at - 1] += 2;
        check(backend, cube, 1, false);

        Random random = new Random(2641);
        var cells = new ArrayList<Integer>();
        for (int i = 0; i < 125; i++) cells.add(i);
        for (int trial = 0; trial < 1500; trial++) {
            Collections.shuffle(cells, random);
            int count = 1 + random.nextInt(cells.size());
            int seeds = trial % 2 == 0 ? 1 : random.nextInt(count + 1);
            int[] xyz = new int[count * 3];
            for (int i = 0; i < count; i++) {
                int cell = cells.get(i);
                xyz[i * 3] = cell / 25 - 2;
                xyz[i * 3 + 1] = cell / 5 % 5 - 2;
                xyz[i * 3 + 2] = cell % 5 - 2;
            }
            check(backend, xyz, seeds, reference(xyz, seeds));
        }
    }

    /** Independent, deliberately quadratic adjacency oracle for small batches. */
    private static boolean reference(int[] xyz, int seeds) {
        boolean[] seen = new boolean[xyz.length / 3];
        var queue = new ArrayDeque<Integer>();
        for (int i = 0; i < seeds; i++) {
            seen[i] = true;
            queue.add(i * 3);
        }
        while (!queue.isEmpty()) {
            int a = queue.remove();
            for (int b = 0; b < xyz.length; b += 3) {
                if (seen[b / 3]) continue;
                long distance = Math.abs((long) xyz[a] - xyz[b]) + Math.abs((long) xyz[a + 1] - xyz[b + 1])
                        + Math.abs((long) xyz[a + 2] - xyz[b + 2]);
                if (distance == 1) {
                    seen[b / 3] = true;
                    queue.add(b);
                }
            }
        }
        for (boolean reached : seen) if (!reached) return false;
        return true;
    }

    private static void check(HullConnectivity backend, int[] xyz, int seeds, boolean expected) {
        int[] original = xyz.clone();
        if (backend.allReachSeeds(xyz, seeds) != expected)
            throw new AssertionError("Expected " + expected + " for " + xyz.length / 3 + " cells, seeds=" + seeds);
        if (!Arrays.equals(original, xyz)) throw new AssertionError("Backend modified the input");
    }

    private static void invalid(HullConnectivity backend, int[] xyz, int seeds) {
        try {
            backend.allReachSeeds(xyz, seeds);
            throw new AssertionError("Malformed batch accepted");
        } catch (IllegalArgumentException expected) {
            // A malformed batch is a caller bug, not a disconnected hull.
        }
    }
}
