package com.yichede.yichederrpg.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;
import com.yichede.yichederrpg.dungeon.DungeonManager.BlockEdit;
import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;

/** Frozen 1.1.188 reference planner, test-only. Never packaged in the mod. */
public final class DungeonLayoutEquivalenceTest {
    private static final int SPAWN_PLATFORM_RADIUS = 5;
    private static final int SPAWN_STAIR_LENGTH = 10;
    public static int run() {
        int checks = 0;
        for (var type : DungeonType.values()) {
            for (var center : List.of(BlockPos.ZERO, new BlockPos(-8200, 90, 2048), new BlockPos(900000, 72, -440000))) {
                var expected = createSpawnPlatformEdits(type, center);
                var actual = DungeonSpawnPlatformLayout.create(type, center);
                if (!expected.equals(actual)) throw new AssertionError("Placement order/state/flags changed: " + type + center);
                checks += expected.size();
            }
        }
        return checks;
    }

    private static List<BlockEdit> createSpawnPlatformEdits(DungeonType type, BlockPos center) {
        BlockState floor = switch (type) {
            case DESERT -> Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            case ICE -> Blocks.PACKED_ICE.defaultBlockState();
            case NETHER -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            case END, END_OUTER -> Blocks.END_STONE_BRICKS.defaultBlockState();
            case RIFT -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case HERB_REALM -> Blocks.BEDROCK.defaultBlockState();
            case ANCIENT_CAVE -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            default -> Blocks.STONE_BRICKS.defaultBlockState();
        };
        BlockState rail = switch (type) {
            case NETHER -> Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
            case END, END_OUTER -> Blocks.END_STONE_BRICK_WALL.defaultBlockState();
            case RIFT -> Blocks.COBBLED_DEEPSLATE_WALL.defaultBlockState();
            case HERB_REALM -> Blocks.BEDROCK.defaultBlockState();
            case ANCIENT_CAVE -> Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState();
            default -> Blocks.COBBLESTONE_WALL.defaultBlockState();
        };

        List<BlockEdit> edits = new ArrayList<>();
        for (int dx = -SPAWN_PLATFORM_RADIUS; dx <= SPAWN_PLATFORM_RADIUS; dx++) {
            for (int dz = -SPAWN_PLATFORM_RADIUS; dz <= SPAWN_PLATFORM_RADIUS; dz++) {
                edits.add(new BlockEdit(center.offset(dx, -1, dz), floor, 2));
                edits.add(new BlockEdit(center.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 2));
                edits.add(new BlockEdit(center.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 2));
                edits.add(new BlockEdit(center.offset(dx, 2, dz), Blocks.AIR.defaultBlockState(), 2));

                boolean edge = Math.abs(dx) == SPAWN_PLATFORM_RADIUS || Math.abs(dz) == SPAWN_PLATFORM_RADIUS;
                boolean entrance = Math.abs(dx) <= 1 && dz == SPAWN_PLATFORM_RADIUS;
                if (type == DungeonType.END) {
                    entrance = dx == -SPAWN_PLATFORM_RADIUS && Math.abs(dz) <= 1;
                }
                if (edge && !entrance) {
                    edits.add(new BlockEdit(center.offset(dx, 0, dz), rail, 2));
                }
            }
        }
        edits.add(new BlockEdit(center.offset(0, 0, 0), Blocks.TORCH.defaultBlockState(), 2));
        edits.add(new BlockEdit(center.offset(SPAWN_PLATFORM_RADIUS - 1, 0, SPAWN_PLATFORM_RADIUS - 1), Blocks.TORCH.defaultBlockState(), 2));
        edits.add(new BlockEdit(center.offset(-(SPAWN_PLATFORM_RADIUS - 1), 0, SPAWN_PLATFORM_RADIUS - 1), Blocks.TORCH.defaultBlockState(), 2));
        if (type == DungeonType.END) {
            addEndSpawnBridgeEdits(edits, center, floor, rail);
        } else if (type != DungeonType.ANCIENT_CAVE) {
            addSpawnStairEdits(edits, center, floor, rail);
        }
        return edits;
    }

    private static void addEndSpawnBridgeEdits(List<BlockEdit> edits, BlockPos center, BlockState floor, BlockState rail) {
        int y = center.getY() - 1;
        for (int step = 0; step < SPAWN_STAIR_LENGTH; step++) {
            int x = center.getX() - SPAWN_PLATFORM_RADIUS - 1 - step;
            for (int z = center.getZ() - 1; z <= center.getZ() + 1; z++) {
                BlockPos floorPos = new BlockPos(x, y, z);
                edits.add(new BlockEdit(floorPos, floor, 2));
                edits.add(new BlockEdit(floorPos.above(), Blocks.AIR.defaultBlockState(), 2));
                edits.add(new BlockEdit(floorPos.above(2), Blocks.AIR.defaultBlockState(), 2));
            }
            edits.add(new BlockEdit(new BlockPos(x, y + 1, center.getZ() - 2), rail, 2));
            edits.add(new BlockEdit(new BlockPos(x, y + 1, center.getZ() + 2), rail, 2));
            if (step % 5 == 0) {
                edits.add(new BlockEdit(new BlockPos(x, y + 1, center.getZ()), Blocks.TORCH.defaultBlockState(), 2));
            }
        }

        for (int x = center.getX() - SPAWN_PLATFORM_RADIUS - SPAWN_STAIR_LENGTH - 4; x <= center.getX() - SPAWN_PLATFORM_RADIUS - SPAWN_STAIR_LENGTH; x++) {
            for (int z = center.getZ() - 2; z <= center.getZ() + 2; z++) {
                BlockPos pos = new BlockPos(x, y, z);
                edits.add(new BlockEdit(pos, Blocks.END_STONE.defaultBlockState(), 2));
                edits.add(new BlockEdit(pos.above(), Blocks.AIR.defaultBlockState(), 2));
                edits.add(new BlockEdit(pos.above(2), Blocks.AIR.defaultBlockState(), 2));
            }
        }
    }

    private static void addSpawnStairEdits(List<BlockEdit> edits, BlockPos center, BlockState floor, BlockState rail) {
        int startZ = SPAWN_PLATFORM_RADIUS + 1;
        for (int step = 0; step < SPAWN_STAIR_LENGTH; step++) {
            int z = startZ + step;
            int y = -1 - step;
            for (int x = -1; x <= 1; x++) {
                BlockPos stepPos = center.offset(x, y, z);
                edits.add(new BlockEdit(stepPos, floor, 2));
                edits.add(new BlockEdit(stepPos.above(), Blocks.AIR.defaultBlockState(), 2));
                edits.add(new BlockEdit(stepPos.above(2), Blocks.AIR.defaultBlockState(), 2));
            }
            edits.add(new BlockEdit(center.offset(-2, y + 1, z), rail, 2));
            edits.add(new BlockEdit(center.offset(2, y + 1, z), rail, 2));
            if (step % 8 == 0) {
                edits.add(new BlockEdit(center.offset(0, y + 1, z), Blocks.TORCH.defaultBlockState(), 2));
            }
        }

        int bottomZ = startZ + SPAWN_STAIR_LENGTH;
        int bottomY = -1 - SPAWN_STAIR_LENGTH;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = 0; dz <= 4; dz++) {
                BlockPos pos = center.offset(dx, bottomY, bottomZ + dz);
                edits.add(new BlockEdit(pos, floor, 2));
                edits.add(new BlockEdit(pos.above(), Blocks.AIR.defaultBlockState(), 2));
                edits.add(new BlockEdit(pos.above(2), Blocks.AIR.defaultBlockState(), 2));
            }
        }
    }

}
