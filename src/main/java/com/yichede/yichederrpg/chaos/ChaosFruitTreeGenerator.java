package com.yichede.yichederrpg.chaos;

import com.yichede.yichederrpg.block.ChaosDaoFruitBlock;
import com.yichede.yichederrpg.block.DormantChaosFruitTreeCoreBlock;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

public final class ChaosFruitTreeGenerator {
    public static final int TRUNK_HEIGHT = 15;
    public static final int TRUNK_RADIUS = 1;
    public static final int CROWN_RADIUS = 8;

    private ChaosFruitTreeGenerator() {
    }

    public static boolean canGrow(LevelAccessor level, BlockPos base) {
        return firstBlockingPosition(level, base) == null;
    }

    public static BlockPos firstBlockingPosition(LevelAccessor level, BlockPos base) {
        for (BlockPos pos : occupiedPositions(base)) {
            if (!canReplace(level, base, pos)) {
                return pos;
            }
        }
        return null;
    }

    public static void grow(LevelAccessor level, BlockPos base, RandomSource random) {
        boolean preserveCore = level.getBlockState(base).is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get());
        BlockState verticalLog = ModBlocks.CHAOS_FRUIT_TREE_LOG.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState xRoot = ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState zRoot = ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState leaves = ModBlocks.CHAOS_FRUIT_TREE_LEAVES.get().defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, true);

        for (int dx = -TRUNK_RADIUS; dx <= TRUNK_RADIUS; dx++) {
            for (int dz = -TRUNK_RADIUS; dz <= TRUNK_RADIUS; dz++) {
                for (int y = 0; y < TRUNK_HEIGHT; y++) {
                    if (preserveCore && dx == 0 && dz == 0 && y == 0) {
                        BlockState coreState = level.getBlockState(base);
                        level.setBlock(base, coreState
                                .setValue(DormantChaosFruitTreeCoreBlock.AWAKENED, true)
                                .setValue(DormantChaosFruitTreeCoreBlock.VITAL, true)
                                .setValue(DormantChaosFruitTreeCoreBlock.GROWN, true), 3);
                        continue;
                    }
                    level.setBlock(base.offset(dx, y, dz), verticalLog, 3);
                }
            }
        }

        for (int offset = -2; offset <= 2; offset++) {
            placeRoot(level, base.offset(offset, 0, -2), xRoot);
            placeRoot(level, base.offset(offset, 0, 2), xRoot);
            placeRoot(level, base.offset(-2, 0, offset), zRoot);
            placeRoot(level, base.offset(2, 0, offset), zRoot);
        }

        for (int y = 8; y < TRUNK_HEIGHT; y++) {
            int radius = crownRadiusAt(y);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) <= TRUNK_RADIUS && Math.abs(dz) <= TRUNK_RADIUS && y < TRUNK_HEIGHT - 1) {
                        continue;
                    }
                    if (!shouldPlaceLeaf(dx, dz, radius, y)) {
                        continue;
                    }
                    level.setBlock(base.offset(dx, y, dz), leaves, 3);
                }
            }
        }

    }

    public static int spawnFruits(LevelAccessor level, BlockPos base, RandomSource random, int targetCount) {
        int placed = 0;
        int attempts = 0;
        while (placed < targetCount && attempts < 160) {
            attempts++;
            int dx = random.nextInt(CROWN_RADIUS * 2 + 1) - CROWN_RADIUS;
            int dz = random.nextInt(CROWN_RADIUS * 2 + 1) - CROWN_RADIUS;
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                continue;
            }
            if (!shouldPlaceLeaf(dx, dz, CROWN_RADIUS, 8)) {
                continue;
            }
            BlockPos fruitPos = base.offset(dx, 7, dz);
            if (!level.isEmptyBlock(fruitPos)) {
                continue;
            }
            level.setBlock(fruitPos, ModBlocks.CHAOS_DAO_FRUIT_BLOCK.get().defaultBlockState()
                    .setValue(ChaosDaoFruitBlock.MATURE, random.nextInt(5) == 0), 3);
            placed++;
        }
        return placed;
    }

    private static void placeRoot(LevelAccessor level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 3);
    }

    private static int crownRadiusAt(int y) {
        if (y <= 10) {
            return CROWN_RADIUS;
        }
        if (y <= 12) {
            return 7;
        }
        if (y <= 13) {
            return 5;
        }
        return 3;
    }

    private static boolean shouldPlaceLeaf(int dx, int dz, int radius, int y) {
        int absX = Math.abs(dx);
        int absZ = Math.abs(dz);
        if (absX > radius || absZ > radius) {
            return false;
        }
        if (absX == radius && absZ == radius) {
            return false;
        }
        int cornerTrim = Math.max(2, radius / 2);
        if (absX + absZ > radius + cornerTrim) {
            return false;
        }
        return y <= 10 || absX + absZ <= radius + Math.max(1, cornerTrim - 1);
    }

    private static Set<BlockPos> occupiedPositions(BlockPos base) {
        Set<BlockPos> positions = new HashSet<>();
        for (int dx = -TRUNK_RADIUS; dx <= TRUNK_RADIUS; dx++) {
            for (int dz = -TRUNK_RADIUS; dz <= TRUNK_RADIUS; dz++) {
                for (int y = 0; y < TRUNK_HEIGHT; y++) {
                    positions.add(base.offset(dx, y, dz));
                }
            }
        }
        for (int offset = -2; offset <= 2; offset++) {
            positions.add(base.offset(offset, 0, -2));
            positions.add(base.offset(offset, 0, 2));
            positions.add(base.offset(-2, 0, offset));
            positions.add(base.offset(2, 0, offset));
        }
        for (int y = 7; y < TRUNK_HEIGHT; y++) {
            int radius = y == 7 ? CROWN_RADIUS : crownRadiusAt(y);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (shouldPlaceLeaf(dx, dz, radius, y)) {
                        positions.add(base.offset(dx, y, dz));
                    }
                }
            }
        }
        return positions;
    }

    private static boolean canReplace(LevelAccessor level, BlockPos base, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return true;
        }
        if (pos.equals(base) && (state.is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())
                || state.is(ModBlocks.CHAOS_FRUIT_TREE_SAPLING.get()))) {
            return true;
        }
        return state.is(ModBlocks.CHAOS_FRUIT_TREE_LOG.get())
                || state.is(ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get())
                || state.is(ModBlocks.CHAOS_FRUIT_TREE_LEAVES.get())
                || state.is(ModBlocks.CHAOS_DAO_FRUIT_BLOCK.get())
                || state.is(Blocks.MANGROVE_ROOTS)
                || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }
}
