package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class AncientCaveArenaLayout {
    public static final int ARENA_Y = 80;
    public static final int EVENT_OFFSET_Z = 28;
    private static final int APPROACH_START_Z = -22;
    private static final int APPROACH_STAIR_Z = -14;
    private static final int APPROACH_LANDING_Z = -13;

    private AncientCaveArenaLayout() {
    }

    static boolean inEnvelope(double x, double y, double z) {
        if (y < ARENA_Y - 3 || y > ARENA_Y + 12) return false;
        x = Math.abs(x - .5);
        z -= .5;
        if (x <= 5.5 && z >= -5.5 && z <= 5.5 || x <= 2.5 && z >= 5 && z <= EVENT_OFFSET_Z - 12) return true;
        double dz = Math.abs(z - EVENT_OFFSET_Z - 1);
        return x <= 15.5 && dz <= 14.5 && x + dz <= 25;
    }

    public static BlockPos centerForInstance(double instanceCenterX, double instanceCenterZ) {
        return new BlockPos((int) Math.round(instanceCenterX), ARENA_Y,
                (int) Math.round(instanceCenterZ) + EVENT_OFFSET_Z);
    }

    public static BlockPos centerForSpawn(BlockPos spawnCenter) {
        return new BlockPos(spawnCenter.getX(), ARENA_Y, spawnCenter.getZ() + EVENT_OFFSET_Z);
    }

    public static List<BlockPos> sealPositions(BlockPos center) {
        return List.of(
                center.offset(0, 3, -8),
                center.offset(8, 3, 0),
                center.offset(0, 3, 8),
                center.offset(-8, 3, 0)
        );
    }

    private static final class Arena {
        static final DungeonTemplate<Placement> TEMPLATE = new DungeonTemplate<>(
                buildPlacements(BlockPos.ZERO), Placement::new);
    }

    public static List<Placement> createPlacements(BlockPos center) {
        return Arena.TEMPLATE.at(center);
    }

    static List<Placement> fixedTerrain(BlockPos center) {
        List<Placement> placements = new ArrayList<>(DungeonEncounterLayouts.caveShell(center));
        clearLegacyDescendingApproach(placements, center);
        addEntranceApproach(placements, center);
        return placements;
    }

    static List<Placement> activateSeals(BlockPos center) {
        List<Placement> placements = new ArrayList<>(8);
        for (BlockPos seal : sealPositions(center)) {
            placements.add(new Placement(seal, ModBlocks.DUNGEON_EVENT_CORE.get().defaultBlockState(), 3));
            placements.add(new Placement(seal.above(), Blocks.END_ROD.defaultBlockState(), 2));
        }
        return placements;
    }

    static List<Placement> buildPlacements(BlockPos center) {
        var placements = new ArrayList<>(fixedTerrain(center));
        placements.addAll(activateSeals(center));
        // The queued preparation and fallback use exactly the same final state, once per position.
        java.util.Map<BlockPos, Placement> finalEdits = new java.util.LinkedHashMap<>();
        for (Placement placement : placements) finalEdits.put(placement.pos(), placement);
        return List.copyOf(finalEdits.values());
    }

    public static boolean isPrepared(ServerLevel level, BlockPos center) {
        return prepared(level::getBlockState, center);
    }

    static boolean prepared(java.util.function.Function<BlockPos, BlockState> read, BlockPos center) {
        List<BlockPos> seals = sealPositions(center);
        return read.apply(center).is(Blocks.POLISHED_BLACKSTONE_BRICKS)
                && read.apply(center.below(2)).is(Blocks.POLISHED_DEEPSLATE)
                && seals.stream().allMatch(pos -> read.apply(pos).is(ModBlocks.DUNGEON_EVENT_CORE.get()))
                && read.apply(center.offset(0, -1, APPROACH_START_Z)).is(Blocks.POLISHED_BLACKSTONE_BRICKS)
                && read.apply(center.offset(0, -3, APPROACH_START_Z)).is(Blocks.POLISHED_DEEPSLATE)
                && read.apply(center.offset(0, -1, APPROACH_STAIR_Z)).is(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS)
                && read.apply(center.offset(0, 1, APPROACH_LANDING_Z)).isAir();
    }

    public static void placeImmediately(ServerLevel level, BlockPos center) {
        for (Placement placement : createPlacements(center)) {
            level.setBlock(placement.pos(), placement.state(), placement.flags());
        }
    }

    private static void clearLegacyDescendingApproach(List<Placement> placements, BlockPos center) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = APPROACH_START_Z; dz <= -8; dz++) {
                for (int dy = -12; dy <= -2; dy++) {
                    placements.add(new Placement(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2));
                }
            }
        }
    }

    private static void addEntranceApproach(List<Placement> placements, BlockPos center) {
        BlockState floor = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState rail = Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState();
        BlockState stair = Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.SOUTH);

        for (int dz = APPROACH_START_Z; dz < APPROACH_STAIR_Z; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                placements.add(new Placement(center.offset(dx, -1, dz), floor, 2));
                placements.add(new Placement(center.offset(dx, -2, dz),
                        Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2));
                placements.add(new Placement(center.offset(dx, -3, dz),
                        Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2));
                for (int dy = 0; dy <= 3; dy++) {
                    placements.add(new Placement(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2));
                }
            }
            placements.add(new Placement(center.offset(-2, 0, dz), rail, 2));
            placements.add(new Placement(center.offset(2, 0, dz), rail, 2));
        }

        for (int dx = -1; dx <= 1; dx++) {
            placements.add(new Placement(center.offset(dx, -1, APPROACH_STAIR_Z), stair, 2));
            placements.add(new Placement(center.offset(dx, -2, APPROACH_STAIR_Z),
                    Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2));
            placements.add(new Placement(center.offset(dx, -3, APPROACH_STAIR_Z),
                    Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2));
            for (int dy = 0; dy <= 3; dy++) {
                placements.add(new Placement(center.offset(dx, dy, APPROACH_STAIR_Z), Blocks.AIR.defaultBlockState(), 2));
            }
        }
        placements.add(new Placement(center.offset(-2, 0, APPROACH_STAIR_Z), rail, 2));
        placements.add(new Placement(center.offset(2, 0, APPROACH_STAIR_Z), rail, 2));

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = APPROACH_LANDING_Z; dz <= -11; dz++) {
                placements.add(new Placement(center.offset(dx, 0, dz), floor, 2));
                placements.add(new Placement(center.offset(dx, -1, dz),
                        Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2));
                placements.add(new Placement(center.offset(dx, -2, dz),
                        Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2));
                for (int dy = 1; dy <= 3; dy++) {
                    placements.add(new Placement(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2));
                }
            }
        }
    }

    public record Placement(BlockPos pos, BlockState state, int flags) implements DungeonTemplate.Edit {
    }
}
