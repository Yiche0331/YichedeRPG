package com.yichede.yichederrpg.chaos;

import com.yichede.yichederrpg.block.ChaosDaoFruitBlock;
import com.yichede.yichederrpg.block.DormantChaosFruitTreeCoreBlock;
import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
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
        if (isOrchard(level.getBlockState(base))) {
            for (BlockPos offset : ChaosOrchard.SHAPE.keySet()) {
                BlockPos pos = base.offset(offset);
                if (!canReplace(level, base, pos)) return pos;
            }
            return null;
        }
        for (BlockPos pos : occupiedPositions(base)) {
            if (!canReplace(level, base, pos)) {
                return pos;
            }
        }
        return null;
    }

    public static void grow(LevelAccessor level, BlockPos base, RandomSource random) {
        BlockState baseState = level.getBlockState(base);
        boolean preserveCore = baseState.is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get());

        BlockState verticalLog = ModBlocks.CHAOS_FRUIT_TREE_LOG.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState xRoot = ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState zRoot = ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState leaves = ModBlocks.CHAOS_FRUIT_TREE_LEAVES.get().defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, true);

        if (isOrchard(baseState)) {
            var limbX = verticalLog.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
            var limbZ = verticalLog.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
            markGrown(level, base);
            if (level.getBlockEntity(base) instanceof DormantChaosFruitTreeCoreBlockEntity core) {
                core.markLayeredCrown();
            }
            ChaosOrchard.SHAPE.forEach((offset, part) -> {
                BlockState next = switch (part) {
                    case TRUNK -> verticalLog;
                    case LIMB_X -> limbX;
                    case LIMB_Z -> limbZ;
                    case ROOT_X -> xRoot;
                    case ROOT_Z -> zRoot;
                    case LEAF -> leaves;
                    case FRUIT_SPACE -> null;
                };
                if (next != null) level.setBlock(base.offset(offset), next, 3);
            });
            return;
        }
        for (int dx = -TRUNK_RADIUS; dx <= TRUNK_RADIUS; dx++) {
            for (int dz = -TRUNK_RADIUS; dz <= TRUNK_RADIUS; dz++) {
                for (int y = 0; y < TRUNK_HEIGHT; y++) {
                    if (preserveCore && dx == 0 && dz == 0 && y == 0) {
                        markGrown(level, base);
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

    private static boolean isOrchard(BlockState state) {
        return state.is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())
                && !state.getValue(DormantChaosFruitTreeCoreBlock.WILD);
    }

    private static void markGrown(LevelAccessor level, BlockPos base) {
        level.setBlock(base, level.getBlockState(base)
                .setValue(DormantChaosFruitTreeCoreBlock.AWAKENED, true)
                .setValue(DormantChaosFruitTreeCoreBlock.VITAL, true)
                .setValue(DormantChaosFruitTreeCoreBlock.GROWN, true), 3);
    }

    public static int spawnFruits(LevelAccessor level, BlockPos base, RandomSource random, int targetCount) {
        if (targetCount <= 0) return 0;
        int placed = 0;
        boolean orchard = isOrchard(level.getBlockState(base));
        // Mature trees saved before the grove have a solid 3x3 trunk and a flat lower crown.
        if (orchard && level.getBlockEntity(base) instanceof DormantChaosFruitTreeCoreBlockEntity core
                && core.hasLayeredCrown()) {
            var sites = ChaosOrchard.FRUIT_SITES;
            int start = random.nextInt(sites.size());
            for (int i = 0; i < sites.size() && placed < targetCount; i++) {
                if (hangFruit(level, base.offset(sites.get((start + i) % sites.size())), random)) placed++;
            }
            return placed;
        }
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
            if (hangFruit(level, base.offset(dx, 7, dz), random)) placed++;
        }
        // A sparse or nearly full crown can miss its last gap during random sampling.
        // Check live leaves, not a template: previously grown hub trees keep their old shape.
        if (placed < targetCount && orchard) {
            for (int x = -CROWN_RADIUS; x <= CROWN_RADIUS && placed < targetCount; x++) {
                for (int z = -CROWN_RADIUS; z <= CROWN_RADIUS && placed < targetCount; z++) {
                    if (Math.abs(x) <= 1 && Math.abs(z) <= 1 || !shouldPlaceLeaf(x, z, CROWN_RADIUS, 8)) continue;
                    if (hangFruit(level, base.offset(x, 7, z), random)) placed++;
                }
            }
        }
        return placed;
    }

    private static boolean hangFruit(LevelAccessor level, BlockPos pos, RandomSource random) {
        if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.above()).is(ModBlocks.CHAOS_FRUIT_TREE_LEAVES.get()))
            return false;
        return level.setBlock(pos, ModBlocks.CHAOS_DAO_FRUIT_BLOCK.get().defaultBlockState()
                .setValue(ChaosDaoFruitBlock.MATURE, random.nextInt(5) == 0), 3);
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
