package com.yichede.yichederrpg.spiritvein;

import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class SpiritGuidingArrayNetwork {
    private static final int MACHINE_LINK_RADIUS = 2;
    private static final int MACHINE_LINK_Y_RANGE = 1;
    private static final int MAX_NETWORK_BLOCKS = 128;
    private static final int MAX_RELAY_SEGMENTS = 8;
    private static final int MAX_LINKED_NETWORK_BLOCKS = MAX_NETWORK_BLOCKS * (MAX_RELAY_SEGMENTS + 1);
    private static final Direction[] HORIZONTAL_DIRECTIONS = {
            Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private SpiritGuidingArrayNetwork() {
    }

    public static Optional<SpiritVein> findUsableVein(SpiritVeinSavedData data, ServerLevel level, BlockPos origin) {
        Optional<SpiritVein> direct = data.findNearest(level, origin, SpiritVeinTier.HEAVENLY.influenceRadius())
                .filter(vein -> isWithinTierRange(vein, origin));
        if (direct.isPresent()) {
            return direct;
        }

        Set<BlockPos> network = scanLinkedArrays(level, origin);
        if (network.isEmpty()) {
            return Optional.empty();
        }

        String dimension = level.dimension().identifier().toString();
        return data.allVeins().stream()
                .filter(vein -> vein.dimension().equals(dimension))
                .filter(vein -> network.stream().anyMatch(arrayPos -> isWithinTierRange(vein, arrayPos)))
                .min((left, right) -> Double.compare(left.horizontalDistanceToSqr(origin), right.horizontalDistanceToSqr(origin)));
    }

    private static Set<BlockPos> scanLinkedArrays(ServerLevel level, BlockPos origin) {
        Set<BlockPos> visited = new HashSet<>();
        Map<BlockPos, Integer> bestScores = new HashMap<>();
        ArrayDeque<ScanNode> queue = new ArrayDeque<>();
        for (BlockPos start : nearbyArrayPositions(level, origin)) {
            enqueueIfBetter(queue, bestScores, start, MAX_NETWORK_BLOCKS, MAX_RELAY_SEGMENTS);
        }

        while (!queue.isEmpty() && visited.size() < MAX_LINKED_NETWORK_BLOCKS) {
            ScanNode current = queue.removeFirst();
            if (!isGuidingNode(level, current.pos())) {
                continue;
            }
            visited.add(current.pos());
            if (current.remaining() <= 0) {
                continue;
            }

            for (BlockPos next : connectedNeighbors(level, current.pos())) {
                if (visited.size() >= MAX_LINKED_NETWORK_BLOCKS) {
                    break;
                }
                int remaining = current.remaining() - 1;
                int relaysLeft = current.relaysLeft();
                if (isGuidingRelay(level, next) && relaysLeft > 0) {
                    remaining = MAX_NETWORK_BLOCKS;
                    relaysLeft--;
                }
                enqueueIfBetter(queue, bestScores, next, remaining, relaysLeft);
            }
        }
        return visited;
    }

    private static void enqueueIfBetter(ArrayDeque<ScanNode> queue, Map<BlockPos, Integer> bestScores,
                                        BlockPos pos, int remaining, int relaysLeft) {
        int score = relaysLeft * (MAX_NETWORK_BLOCKS + 1) + remaining;
        Integer previous = bestScores.get(pos);
        if (previous == null || score > previous) {
            BlockPos immutable = pos.immutable();
            bestScores.put(immutable, score);
            queue.addLast(new ScanNode(immutable, remaining, relaysLeft));
        }
    }

    private static Set<BlockPos> nearbyArrayPositions(ServerLevel level, BlockPos origin) {
        Set<BlockPos> starts = new HashSet<>();
        for (int dx = -MACHINE_LINK_RADIUS; dx <= MACHINE_LINK_RADIUS; dx++) {
            for (int dz = -MACHINE_LINK_RADIUS; dz <= MACHINE_LINK_RADIUS; dz++) {
                for (int dy = -MACHINE_LINK_Y_RANGE; dy <= MACHINE_LINK_Y_RANGE; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (isGuidingNode(level, pos)) {
                        starts.add(pos.immutable());
                    }
                }
            }
        }
        return starts;
    }

    private static Set<BlockPos> connectedNeighbors(ServerLevel level, BlockPos pos) {
        Set<BlockPos> neighbors = new HashSet<>();
        for (Direction direction : HORIZONTAL_DIRECTIONS) {
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos next = pos.relative(direction).offset(0, dy, 0);
                if (isGuidingNode(level, next)) {
                    neighbors.add(next.immutable());
                }
            }
        }
        BlockPos above = pos.above();
        if (isGuidingNode(level, above)) {
            neighbors.add(above.immutable());
        }
        BlockPos below = pos.below();
        if (isGuidingNode(level, below)) {
            neighbors.add(below.immutable());
        }
        return neighbors;
    }

    private static boolean isGuidingNode(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        return level.getBlockState(pos).is(ModBlocks.SPIRIT_GUIDING_ARRAY.get())
                || level.getBlockState(pos).is(ModBlocks.SPIRIT_GUIDING_RELAY.get())
                || level.getBlockState(pos).is(ModBlocks.SPIRIT_GUIDING_STAKE.get());
    }

    private static boolean isGuidingRelay(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(ModBlocks.SPIRIT_GUIDING_RELAY.get());
    }

    private static boolean isWithinTierRange(SpiritVein vein, BlockPos pos) {
        double radius = vein.tier().influenceRadius();
        return vein.horizontalDistanceToSqr(pos) <= radius * radius;
    }

    private record ScanNode(BlockPos pos, int remaining, int relaysLeft) {
    }
}
