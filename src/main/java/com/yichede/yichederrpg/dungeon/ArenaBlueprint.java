package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;

import java.util.*;

import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.CENTER_SPACING;

/** A small immutable index of final, non-air voxels shared across sites and generation workers.
 * Never cache an absolute site, mutable chunk, player, crop selection or event block here. */
final class ArenaBlueprint {
    private static final int PERIOD = CENTER_SPACING / 16;
    private static final BlockPos ORIGIN = new BlockPos(0, DungeonManager.SPAWN_PLATFORM_Y, 0);

    private static final class Herb { static final ArenaBlueprint PLAN = new ArenaBlueprint(DungeonType.HERB_REALM); }
    private static final class Cave { static final ArenaBlueprint PLAN = new ArenaBlueprint(DungeonType.ANCIENT_CAVE); }

    static ArenaBlueprint of(DungeonType type) {
        return switch (type) {
            case HERB_REALM -> Herb.PLAN;
            case ANCIENT_CAVE -> Cave.PLAN;
            default -> throw new IllegalArgumentException("No fixed terrain for " + type);
        };
    }

    static boolean aligned(BlockPos spawn) {
        return spawn.getY() == ORIGIN.getY() && spawn.getX() % CENTER_SPACING == 0
                && spawn.getZ() % CENTER_SPACING == 0;
    }

    private final Map<ChunkPos, Part> parts;
    private final List<ChunkPos> footprint;

    private ArenaBlueprint(DungeonType type) {
        var fixed = new LinkedHashMap<BlockPos, BlockState>();
        overlay(fixed, DungeonSpawnPlatformLayout.create(type, ORIGIN));
        overlay(fixed, type == DungeonType.HERB_REALM ? HerbRealmDungeon.fixedTerrain(ORIGIN)
                : AncientCaveArenaLayout.fixedTerrain(AncientCaveArenaLayout.centerForSpawn(ORIGIN)));
        var byChunk = new LinkedHashMap<ChunkPos, List<Map.Entry<BlockPos, BlockState>>>();
        for (var e : fixed.entrySet()) {
            var p = e.getKey();
            if (Math.abs(p.getX()) >= DungeonTerrainLayout.RADIUS || Math.abs(p.getZ()) >= DungeonTerrainLayout.RADIUS
                    || e.getValue().hasBlockEntity() || !e.getValue().getFluidState().isEmpty())
                throw new IllegalStateException("Invalid fixed terrain at " + p);
            byChunk.computeIfAbsent(ChunkPos.containing(p), k -> new ArrayList<>()).add(e);
        }
        var index = new HashMap<ChunkPos, Part>();
        byChunk.forEach((p, blocks) -> index.put(p, new Part(blocks)));
        parts = Map.copyOf(index);
        footprint = List.copyOf(byChunk.keySet());
    }

    private static void overlay(Map<BlockPos, BlockState> target, List<? extends DungeonTemplate.Edit> edits) {
        // The base is void. A later clear must undo earlier writes, not merely be skipped.
        for (var edit : edits) {
            if (edit.state().isAir()) target.remove(edit.pos());
            else target.put(edit.pos().immutable(), edit.state());
        }
    }

    List<ChunkPos> footprint() { return footprint; }

    private static int local(int chunk) {
        return Math.floorMod(chunk + PERIOD / 2, PERIOD) - PERIOD / 2;
    }

    void build(ChunkAccess chunk) {
        ChunkPos pos = chunk.getPos();
        var part = parts.get(new ChunkPos(local(pos.x()), local(pos.z())));
        if (part != null) part.write(chunk);
    }

    NoiseColumn column(int x, int z, LevelHeightAccessor height) {
        var part = parts.get(new ChunkPos(local(x >> 4), local(z >> 4)));
        var result = new NoiseColumn(height.getMinY(), part == null ? 0 : height.getHeight());
        if (part != null) part.fill(result, (x & 15) | ((z & 15) << 4), height);
        return result;
    }

    // Column-major packing permits height queries without scanning an entire template.
    private static final class Part {
        private final int[] offset = new int[257];
        private final short[] y;
        private final BlockState[] states;

        private static int column(BlockPos p) { return (p.getX() & 15) | ((p.getZ() & 15) << 4); }

        Part(List<Map.Entry<BlockPos, BlockState>> blocks) {
            y = new short[blocks.size()];
            states = new BlockState[blocks.size()];
            for (var block : blocks) offset[column(block.getKey()) + 1]++;
            for (int i = 1; i < offset.length; i++) offset[i] += offset[i-1];
            var cursor = offset.clone();
            for (var block : blocks) {
                int i = cursor[column(block.getKey())]++;
                y[i] = (short)block.getKey().getY();
                states[i] = block.getValue();
            }
        }

        void write(ChunkAccess chunk) {
            int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
            // Start on the empty void heightmaps. Otherwise the first block at Y~80
            // makes ProtoChunk scan all 256 columns down to -80 before the next write.
            if (chunk.getHighestFilledSectionIndex() < 0) {
                chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
                chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
            }
            var p = new BlockPos.MutableBlockPos();
            for (int c = 0; c < 256; c++) {
                for (int i = offset[c]; i < offset[c+1]; i++) {
                    p.set(x + (c & 15), y[i], z + (c >> 4));
                    chunk.setBlockState(p, states[i]);
                    var block = states[i].getBlock();
                    if (block instanceof FenceBlock || block instanceof WallBlock || block instanceof StairBlock)
                        chunk.markPosForPostProcessing(p);
                }
            }
        }

        void fill(NoiseColumn result, int c, LevelHeightAccessor height) {
            for (int i = offset[c]; i < offset[c+1]; i++)
                if (!height.isOutsideBuildHeight(y[i])) result.setSolid(y[i]);
        }
    }
}
