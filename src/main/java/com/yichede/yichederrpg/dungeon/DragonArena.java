package com.yichede.yichederrpg.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseColumn;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.DRAGON_LANDING_X;

/** Pure terrain plan. Chunk workers and the entry queue use the same seed and integer altar. */
record DragonArena(int x, int z, long seed, Shape shape, List<Spire> spires) {
    static final int FLOOR = 60, LANDING = 64, ENTRY_Y = 49, EXTENT = 152;
    enum Shape { CROWN, CRESCENT, TERRACES, STAR, RIFT }
    record Spire(int x, int z, int radius, int top, boolean cage) {
        BlockPos crystal() { return new BlockPos(x, top + 1, z); }
    }
    static BlockPos entry(BlockPos center) {
        return new BlockPos(center.getX() + DRAGON_LANDING_X, ENTRY_Y, center.getZ());
    }
    static BlockPos center(BlockPos entry) {
        return new BlockPos(entry.getX() - DRAGON_LANDING_X, 0, entry.getZ());
    }
    static DragonArena at(long worldSeed, int x, int z) {
        // Pack the signed pair before mixing; XORing signed products aliases mirrored grid locations.
        long pair = ((long)x << 32) | (z & 0xffffffffL);
        long seed = new SplittableRandom(worldSeed ^ pair).nextLong();
        var random = new SplittableRandom(seed);
        Shape shape = Shape.values()[random.nextInt(Shape.values().length)];
        var spires = new ArrayList<Spire>(10);
        int[] heights = {0,1,2,3,4,5,6,7,8,9};
        for (int i = 9; i > 0; i--) {
            int j = random.nextInt(i + 1), swap = heights[i];
            heights[i] = heights[j];
            heights[j] = swap;
        }
        // Half-sector phase keeps the approach along +X clear, even for the widest tower.
        for (int i = 0; i < 10; i++) {
            double angle = (i + .5) * Math.PI / 5;
            int r = random.nextInt(41, 46), tier = heights[i];
            spires.add(new Spire(x + (int)Math.round(r * Math.cos(angle)), z + (int)Math.round(r * Math.sin(angle)),
                    2 + tier / 3, 76 + tier * 3, tier == 1 || tier == 2));
        }
        return new DragonArena(x, z, seed, shape, List.copyOf(spires));
    }

    private record Column(int bottom, int top, int rim, Spire spire, int dx, int dz) {
        static final Column AIR = new Column(0,-1,0,null,0,0);
        int highest() {
            if (spire == null) return top;
            if (spire.cage && Math.abs(dx) <= 2 && Math.abs(dz) <= 2) return spire.top + 4;
            return dx == 0 && dz == 0 ? spire.top : top;
        }
        BlockState block(int y) {
            if (spire == null) {
                if (rim > 0 && y > top - rim) return Blocks.BEDROCK.defaultBlockState();
                return Blocks.END_STONE.defaultBlockState();
            }
            if (y <= top) return Blocks.OBSIDIAN.defaultBlockState();
            if (y == spire.top && dx == 0 && dz == 0) return Blocks.BEDROCK.defaultBlockState();
            boolean edgeX = Math.abs(dx) == 2, edgeZ = Math.abs(dz) == 2, roof = y == spire.top + 4;
            if (y <= spire.top || !(edgeX || edgeZ || roof)) return Blocks.AIR.defaultBlockState();
            return Blocks.IRON_BARS.defaultBlockState()
                    .setValue(IronBarsBlock.NORTH, (edgeX || roof) && dz != -2)
                    .setValue(IronBarsBlock.SOUTH, (edgeX || roof) && dz != 2)
                    .setValue(IronBarsBlock.WEST, (edgeZ || roof) && dx != -2)
                    .setValue(IronBarsBlock.EAST, (edgeZ || roof) && dx != 2);
        }
    }

    /** Local coordinates only. The playable core and the path from the bridge never fracture. */
    private Column column(int wx, int wz) {
        int dx = wx - x, dz = wz - z;
        if (Math.abs(dx) > EXTENT || Math.abs(dz) > EXTENT) return Column.AIR;
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r > EXTENT) return Column.AIR;
        if (r < 4) {
            if (r == 0) return new Column(16, LANDING - 1, 5, null, 0, 0);
            return new Column(16, FLOOR, 2, null, 0, 0);
        }
        if (r > 33 && r < 53) {
            for (Spire spire : spires) {
                int a = wx - spire.x, b = wz - spire.z;
                if (a * a + b * b <= spire.radius * spire.radius + 1)
                    return new Column(18, spire.top - 1, 0, spire, a, b);
                if (spire.cage && Math.abs(a) <= 2 && Math.abs(b) <= 2)
                    return new Column(18, spire.top - 1, 0, spire, a, b);
            }
        }
        if (dx >= 0 && dx <= 124 && Math.abs(dz) <= 5) {
            int y = FLOOR - Math.clamp((dx - 51) / 4, 0, 12);
            return new Column(16 + dx / 6, y, 0, null, 0, 0);
        }
        double phase = (seed >>> 11) * 0x1.0p-53 * Math.PI * 2;
        double a = Math.atan2(dz, dx) + phase;
        double rough = Math.sin(dx * .126 + phase) * Math.cos(dz * .094 - phase) + .32 * Math.sin(dx * .29 + dz * .22);
        double edge = switch (shape) {
            case CROWN -> 119 + 12 * Math.cos(8 * a);
            case CRESCENT -> 112 + 24 * Math.sin(a) - 6 * Math.cos(2 * a);
            case TERRACES -> 120 + 9 * Math.sin(3 * a);
            case STAR -> 109 + 24 * Math.cos(5 * a);
            case RIFT -> 119 - 37 * Math.pow(Math.abs(Math.sin(3 * a)), 10);
        };
        edge += rough * 5;
        if (r > edge) return Column.AIR;
        double spread = Math.clamp((r - 12) / 54.0, 0, 1);
        double y = FLOOR + spread * (rough * 4 + Math.sin(3 * a) * 2 - 13 * Math.pow(r / edge, 3));
        if (shape == Shape.TERRACES) y = Math.round(y / 3) * 3;
        int top = (int)Math.round(y);
        int thickness = (int)Math.round(5 + 39 * (1 - r / edge) + rough * 3);
        return new Column(top - Math.max(3, thickness), top, 0, null, 0, 0);
    }
    NoiseColumn base(int wx, int wz, LevelHeightAccessor height) {
        var result = new NoiseColumn(height.getMinY(), height.getHeight());
        Column c = column(wx, wz);
        for (int y = Math.max(height.getMinY(), c.bottom); y <= Math.min(c.highest(), height.getMaxY()); y++)
            if (!c.block(y).isAir()) result.setSolid(y);
        return result;
    }

    /** This generator owns an empty protochunk; do not update neighbors, schedule ticks or load other chunks. */
    ChunkAccess build(ChunkAccess chunk) {
        var p = chunk.getPos();
        var columns = new Column[256];
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int i = 0; i < columns.length; i++) {
            Column c = column(p.getMinBlockX() + (i & 15), p.getMinBlockZ() + (i >> 4));
            columns[i] = c;
            if (c == Column.AIR) continue;
            min = Math.min(min, c.bottom);
            max = Math.max(max, c.highest());
        }
        for (int j = 0; j < chunk.getSections().length; j++) {
            int start = chunk.getMinY() + (j << 4);
            if (start > max || start + 15 < min) continue;
            var section = chunk.getSection(j);
            section.acquire();
            try {
                var states = section.getStates();
                for (int i = 0; i < columns.length; i++) {
                    Column c = columns[i];
                    int first = Math.max(start, c.bottom), last = Math.min(start + 15, c.highest());
                    if (first > last) continue;
                    int x = i & 15, z = i >> 4;
                    int solid = Math.min(last, c.top - c.rim);
                    if (solid >= first) states.fillUnchecked(x, first - start, z, x, solid - start, z, c.block(first));
                    for (int y = Math.max(first, solid + 1); y <= last; y++) {
                        BlockState b = c.block(y);
                        if (!b.isAir()) states.fillUnchecked(x, y - start, z, x, y - start, z, b);
                    }
                }
            } finally {
                section.release();
            }
            section.recalcBlockCounts();
        }
        return chunk;
    }
}
