package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;

/** Occupied bounds, independent of the immutable assembly coordinate frame. */
public record WarshipHullBounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public static WarshipHullBounds of(Iterable<BlockPos> positions) {
        WarshipHullBounds result = null;
        for (BlockPos pos : positions) result = result == null
                ? new WarshipHullBounds(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ())
                : result.include(pos);
        return result == null ? new WarshipHullBounds(0, 0, 0, 0, 0, 0) : result;
    }
    public WarshipHullBounds include(BlockPos pos) {
        return new WarshipHullBounds(Math.min(minX, pos.getX()), Math.min(minY, pos.getY()), Math.min(minZ, pos.getZ()),
                Math.max(maxX, pos.getX()), Math.max(maxY, pos.getY()), Math.max(maxZ, pos.getZ()));
    }
    public boolean fits() {
        return (long) maxX - minX < WarshipConstants.MAX_DOCK_SIDE
                && (long) maxZ - minZ < WarshipConstants.MAX_DOCK_SIDE
                && (long) maxY - minY < WarshipConstants.MAX_VERTICAL_SPAN;
    }
    public boolean contains(double x, double y, double z, double margin) {
        return x >= minX - margin && x < maxX + 1 + margin
                && y >= minY - margin && y < maxY + 1 + margin
                && z >= minZ - margin && z < maxZ + 1 + margin;
    }
}
