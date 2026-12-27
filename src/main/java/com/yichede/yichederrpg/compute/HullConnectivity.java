package com.yichede.yichederrpg.compute;

/** Synchronous six-face connectivity over a batch of unique grid cells. */
@FunctionalInterface
public interface HullConnectivity {
    HullConnectivity DEFAULT = JavaHullConnectivity::allReachSeeds;

    /**
     * The first seedCount cells are already connected through the hull. Every other cell
     * must be reachable from at least one seed. An empty batch succeeds without a seed.
     * xyz is a borrowed, read-only sequence of signed int32 triples; never retain it.
     */
    boolean allReachSeeds(int[] xyz, int seedCount);
}
