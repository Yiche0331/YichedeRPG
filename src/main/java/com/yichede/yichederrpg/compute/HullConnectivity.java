package com.yichede.yichederrpg.compute;

/** Synchronous six-face connectivity over a batch of unique grid cells. */
@FunctionalInterface
public interface HullConnectivity {
    HullConnectivity DEFAULT = AdaptiveHullConnectivity.load();

    /** Resolve the optional native library during server startup, not on the first player's refit. */
    static void prepare() {
        if (!DEFAULT.allReachSeeds(new int[]{0, 0, 0, 1, 0, 0}, 1))
            throw new IllegalStateException("Hull connectivity warmup failed");
    }

    /**
     * The first seedCount cells are already connected through the hull. Every other cell
     * must be reachable from at least one seed. An empty batch succeeds without a seed.
     * xyz is a borrowed, read-only sequence of signed int32 triples; never retain it.
     */
    boolean allReachSeeds(int[] xyz, int seedCount);
}
