package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;

public record DockBounds(int minX, int maxX, int baseY, int minZ, int maxZ) {
    public boolean containsHorizontal(BlockPos pos) {
        return pos.getX() > minX && pos.getX() < maxX
                && pos.getZ() > minZ && pos.getZ() < maxZ;
    }

    public boolean containsHull(BlockPos pos) {
        return containsHorizontal(pos)
                && pos.getY() > baseY
                && pos.getY() <= baseY + WarshipConstants.MAX_VERTICAL_SPAN;
    }

    public boolean validSize() {
        int width = maxX - minX - 1;
        int depth = maxZ - minZ - 1;
        return width > 0 && depth > 0
                && width <= WarshipConstants.MAX_DOCK_SIDE
                && depth <= WarshipConstants.MAX_DOCK_SIDE;
    }

    public long horizontalArea() {
        return (long) Math.max(0, maxX - minX - 1) * Math.max(0, maxZ - minZ - 1);
    }

    public BlockPos[] corners() {
        return new BlockPos[]{
                new BlockPos(minX, baseY, minZ),
                new BlockPos(minX, baseY, maxZ),
                new BlockPos(maxX, baseY, minZ),
                new BlockPos(maxX, baseY, maxZ)
        };
    }
}
