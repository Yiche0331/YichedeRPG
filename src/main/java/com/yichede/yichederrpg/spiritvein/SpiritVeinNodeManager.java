package com.yichede.yichederrpg.spiritvein;

import com.yichede.yichederrpg.block.SpiritVeinNodeBlock;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class SpiritVeinNodeManager {
    private static final int EXISTING_SEARCH_RADIUS = 24;
    private static final int PLACE_SEARCH_RADIUS = 8;

    private SpiritVeinNodeManager() {
    }

    public static boolean ensureNode(ServerLevel level, SpiritVein vein) {
        if (level.dimension() != Level.OVERWORLD || vein == null) {
            return false;
        }

        Optional<BlockPos> stored = vein.nodePos();
        if (stored.isPresent()) {
            BlockPos storedPos = stored.get();
            if (!level.hasChunkAt(storedPos)) {
                return false;
            }
            if (isNode(level, storedPos)) {
                syncNodeTier(level, storedPos, vein);
                return false;
            }
            vein.clearNodePos();
        }

        boolean changed = false;
        List<BlockPos> existingNodes = findExistingNodes(level, vein.center());
        if (!existingNodes.isEmpty()) {
            BlockPos keep = selectBestNode(existingNodes, vein.center());
            syncNodeTier(level, keep, vein);
            removeDuplicateNodes(level, existingNodes, keep);
            changed |= vein.setNodePos(keep);
            return changed || existingNodes.size() > 1;
        }

        Optional<BlockPos> placed = findPlacePosition(level, vein.center());
        if (placed.isEmpty()) {
            return vein.clearNodePos();
        }

        BlockPos pos = placed.get();
        level.setBlock(pos, SpiritVeinNodeBlock.stateForTier(vein.tier()),
                Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
        changed |= vein.setNodePos(pos);
        return changed;
    }

    private static void syncNodeTier(ServerLevel level, BlockPos pos, SpiritVein vein) {
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.SPIRIT_VEIN_NODE.get())
                && state.hasProperty(SpiritVeinNodeBlock.TIER)
                && state.getValue(SpiritVeinNodeBlock.TIER) != vein.tier().ordinal()) {
            level.setBlock(pos, state.setValue(SpiritVeinNodeBlock.TIER, vein.tier().ordinal()),
                    Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
        }
    }

    private static boolean isNode(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.SPIRIT_VEIN_NODE.get());
    }

    private static List<BlockPos> findExistingNodes(ServerLevel level, BlockPos center) {
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        int minY = level.getMinY();
        int maxY = level.getMaxY() - 1;
        for (int dx = -EXISTING_SEARCH_RADIUS; dx <= EXISTING_SEARCH_RADIUS; dx++) {
            for (int dz = -EXISTING_SEARCH_RADIUS; dz <= EXISTING_SEARCH_RADIUS; dz++) {
                mutable.set(center.getX() + dx, center.getY(), center.getZ() + dz);
                if (!level.hasChunkAt(mutable)) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    mutable.set(center.getX() + dx, y, center.getZ() + dz);
                    if (isNode(level, mutable)) {
                        found.add(mutable.immutable());
                    }
                }
            }
        }
        return found;
    }

    private static BlockPos selectBestNode(List<BlockPos> positions, BlockPos center) {
        return positions.stream()
                .min(Comparator.comparingDouble(pos -> pos.distSqr(center)))
                .orElse(positions.get(0));
    }

    private static void removeDuplicateNodes(ServerLevel level, List<BlockPos> positions, BlockPos keep) {
        for (BlockPos pos : positions) {
            if (!pos.equals(keep) && isNode(level, pos)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
            }
        }
    }

    private static Optional<BlockPos> findPlacePosition(ServerLevel level, BlockPos center) {
        Optional<BlockPos> exact = surfaceAt(level, center.getX(), center.getZ());
        if (exact.isPresent() && canPlaceNode(level, exact.get())) {
            return exact;
        }

        for (int radius = 1; radius <= PLACE_SEARCH_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                Optional<BlockPos> northSouth = firstSafeSurface(level, center.getX() + dx, center.getZ() - radius,
                        center.getX() + dx, center.getZ() + radius);
                if (northSouth.isPresent()) {
                    return northSouth;
                }
            }
            for (int dz = -radius + 1; dz <= radius - 1; dz++) {
                Optional<BlockPos> westEast = firstSafeSurface(level, center.getX() - radius, center.getZ() + dz,
                        center.getX() + radius, center.getZ() + dz);
                if (westEast.isPresent()) {
                    return westEast;
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<BlockPos> firstSafeSurface(ServerLevel level, int x1, int z1, int x2, int z2) {
        Optional<BlockPos> first = surfaceAt(level, x1, z1);
        if (first.isPresent() && canPlaceNode(level, first.get())) {
            return first;
        }
        Optional<BlockPos> second = surfaceAt(level, x2, z2);
        if (second.isPresent() && canPlaceNode(level, second.get())) {
            return second;
        }
        return Optional.empty();
    }

    private static Optional<BlockPos> surfaceAt(ServerLevel level, int x, int z) {
        if (!level.hasChunkAt(new BlockPos(x, level.getMinY(), z))) {
            return Optional.empty();
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return Optional.of(new BlockPos(x, y, z));
    }

    private static boolean canPlaceNode(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) {
            return false;
        }

        BlockState target = level.getBlockState(pos);
        if (!target.isAir() && !target.canBeReplaced()) {
            return false;
        }
        if (!target.getFluidState().isEmpty()) {
            return false;
        }

        BlockPos belowPos = pos.below();
        if (!level.isInWorldBounds(belowPos)) {
            return false;
        }
        BlockState below = level.getBlockState(belowPos);
        if (below.is(Blocks.AIR) || !below.getFluidState().isEmpty()) {
            return false;
        }
        return below.isFaceSturdy(level, belowPos, Direction.UP);
    }
}
