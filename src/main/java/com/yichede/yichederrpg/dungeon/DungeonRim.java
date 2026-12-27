package com.yichede.yichederrpg.dungeon;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.NoiseColumn;

import static com.yichede.yichederrpg.dungeon.DungeonBounds.*;
import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.RADIUS;

/** Continuous, seed-dependent strata. No neighbor chunk lookups, block ticks, ores or loot. */
final class DungeonRim {
    private DungeonRim() {}

    private static double noise(long seed, int x, int z, int size) {
        int ix = Math.floorDiv(x, size), iz = Math.floorDiv(z, size);
        double u = (x & (size - 1)) / (double) size, v = (z & (size - 1)) / (double) size;
        double a = wave(seed, ix, iz), b = wave(seed, ix + 1, iz);
        double c = wave(seed, ix, iz + 1), d = wave(seed, ix + 1, iz + 1);
        return (a + (b - a) * u) * (1 - v) + (c + (d - c) * u) * v;
    }

    private static double wave(long seed, int x, int z) {
        long v = seed ^ (x * 341873128712L + z * 132897987541L);
        v = (v ^ (v >>> 30)) * 0xbf58476d1ce4e5b9L;
        v = (v ^ (v >>> 27)) * 0x94d049bb133111ebL;
        return ((v ^ (v >>> 31)) >>> 11) * 0x1.0p-52 - 1;
    }

    private static BlockState body(Theme theme) {
        return (switch (theme) {
            case PLAINS -> Blocks.STONE;
            case ICE -> Blocks.PACKED_ICE;
            case DESERT -> Blocks.SANDSTONE;
            case RIFT -> Blocks.DEEPSLATE;
            case NETHER -> Blocks.BLACKSTONE;
            case END, END_OUTER -> Blocks.END_STONE;
        }).defaultBlockState();
    }

    private record Column(int bottom, int top, BlockState cap, int capDepth) {
        private static final Column EMPTY = new Column(1, 0, null, 0);
    }

    private static Column column(Theme theme, long seed, int x, int z, double radius, int floor) {
        if (radius > VISUAL_LIMIT) return Column.EMPTY;
        double coarse = noise(seed, x, z, 32);
        double detail = noise(seed + 13, x, z, 8);
        double ridge = Math.clamp((radius - TRANSITION) / (RADIUS - TRANSITION), 0, 1);
        double tail = Math.clamp((VISUAL_LIMIT - radius) / (VISUAL_LIMIT - RADIUS), 0, 1);
        double lift = ridge * ridge * (3 - 2 * ridge) * tail;
        int top, bottom = floor;
        BlockState cap;
        int depth = 3;
        switch (theme) {
            case END, END_OUTER -> {
                // Fewer and thinner shards near the edge. The dragon nest's storm is much sparser.
                double shard = coarse + .30 * detail - .60 * ridge - (theme == Theme.END ? .24 : 0);
                if (shard < .10 || radius >= RADIUS) return Column.EMPTY;
                top = 55 + (int) (coarse * 11 + detail * 4);
                bottom = top - 2 - (int) (shard * 25);
                cap = (theme == Theme.END && detail > .4 ? Blocks.OBSIDIAN : Blocks.END_STONE).defaultBlockState();
            }
            case PLAINS -> {
                top = 67 + (int) (8 * coarse + 3 * detail + lift * (64 + 32 * coarse + 10 * detail));
                cap = (top > 115 ? Blocks.SNOW_BLOCK : top > 88 ? Blocks.ANDESITE : Blocks.GRASS_BLOCK).defaultBlockState();
                depth = top > 88 ? 3 : 1;
            }
            case DESERT -> {
                int ledge = (int) (lift * (72 + 29 * coarse + 9 * detail));
                top = 66 + (int) (4 * coarse + detail) + ledge / 5 * 5;
                cap = (ledge > 15 && ledge % 17 < 8 ? Blocks.RED_SANDSTONE : Blocks.CUT_SANDSTONE).defaultBlockState();
            }
            case ICE -> {
                top = 65 + (int) (6 * coarse + 2 * detail + lift * (58 + 34 * coarse + 22 * detail));
                cap = (detail > .34 ? Blocks.BLUE_ICE : Blocks.SNOW_BLOCK).defaultBlockState();
                depth = 2 + (int) (ridge * 5);
            }
            case NETHER -> {
                // Low magma shelf followed by a basalt escarpment sealing the Nether roof.
                top = 32 + (int) (detail * 4 + Math.min(1, Math.max(0, (ridge - .22) * 1.6))
                        * tail * (117 + 11 * coarse + 10 * detail));
                cap = (top < 40 ? Blocks.MAGMA_BLOCK : Blocks.BASALT).defaultBlockState();
            }
            case RIFT -> {
                top = 84 + (int) (coarse * 8 + detail * 4 + lift * (95 + 22 * coarse));
                cap = (detail > .55 ? Blocks.CALCITE : Blocks.TUFF).defaultBlockState();
                depth = 5;
            }
            default -> throw new IllegalStateException("Unexpected rim " + theme);
        }
        return new Column(bottom, top, cap, depth);
    }

    private static Column blend(Column target, double radius, int naturalTop) {
        int top = (int) Math.round(naturalTop + (target.top - naturalTop) *
                Math.clamp((radius - TRANSITION) / (BLEND_END - TRANSITION), 0, 1));
        return top == target.top ? target : new Column(target.bottom, top, target.cap, target.capDepth);
    }

    private static int surface(ChunkAccess chunk, int localX, int localZ) {
        for (int s = chunk.getHighestFilledSectionIndex(); s >= 0; s--) {
            LevelChunkSection section = chunk.getSection(s);
            if (section.hasOnlyAir()) continue;
            for (int y = 15; y >= 0; y--)
                if (!section.getBlockState(localX, y, localZ).isAir()) return chunk.getMinY() + 16 * s + y;
        }
        return chunk.getMinY() - 1;
    }

    static NoiseColumn base(Theme theme, long seed, int x, int z, double radius, LevelHeightAccessor height,
                            int minTerrainY, NoiseColumn natural) {
        NoiseColumn result = new NoiseColumn(height.getMinY(), height.getHeight());
        Column column = column(theme, seed, x, z, radius, Math.max(minTerrainY, height.getMinY()));
        if (natural != null) column = blend(column, radius, natural.topBlockY());
        for (int y = Math.max(column.bottom, height.getMinY()); y <= Math.min(column.top, height.getMaxY()); y++)
            result.setSolid(y);
        return result;
    }

    static ChunkAccess build(ChunkAccess chunk, Frame frame, Theme theme, long seed, int minTerrainY, boolean crossing) {
        int originX = chunk.getPos().getMinBlockX(), originZ = chunk.getPos().getMinBlockZ();
        int floor = chunk.getMinY();
        Column[] columns = new Column[256];
        int highest = floor - 1, lowest = chunk.getMaxY() + 1, i = 0;
        int commonTop = chunk.getMaxY(), commonBottom = floor;
        for (int z = originZ; z < originZ + 16; z++) {
            for (int x = originX; x < originX + 16; x++, i++) {
                double radius = frame.distance(x, z);
                if (crossing && radius < TRANSITION) continue;
                Column c = column(theme, seed, x, z, radius, Math.max(minTerrainY, floor));
                if (crossing && radius < BLEND_END && theme != Theme.END && theme != Theme.END_OUTER)
                    c = blend(c, radius, surface(chunk, x & 15, z & 15));
                columns[i] = c;
                highest = Math.max(highest, c.top);
                lowest = Math.min(lowest, c.bottom);
                commonBottom = Math.max(commonBottom, c.bottom);
                commonTop = Math.min(commonTop, c.top - c.capDepth);
            }
        }
        BlockState stone = body(theme);
        // Terrain owns this protochunk exclusively. Keep its biome palettes; Minecraft primes
        // both gameplay and worldgen heightmaps immediately after the returned future.
        LevelChunkSection[] sections = chunk.getSections();
        for (int index = 0; index < sections.length; index++) {
            int y = floor + index * 16;
            LevelChunkSection section = sections[index];
            if ((y > highest || y + 15 < lowest) && (!crossing || section.hasOnlyAir())) continue;
            if (!crossing && y >= commonBottom && y + 15 <= commonTop) {
                sections[index] = new LevelChunkSection(section.getStates().recreate(stone, 0), section.getBiomes());
                continue;
            }

            section.acquire();
            try {
                var states = section.getStates();
                boolean clear = crossing && !section.hasOnlyAir();
                for (i = 0; i < 256; i++) {
                    Column c = columns[i];
                    if (c == null) continue; // Interior column of a straddling chunk.
                    int x = i & 15, z = i >> 4;
                    if (clear) states.fillUnchecked(x, 0, z, x, 15, z, Blocks.AIR.defaultBlockState());
                    int first = Math.max(0, c.bottom - y), last = Math.min(15, c.top - y);
                    if (first > last) continue;
                    int split = Math.clamp(c.top - c.capDepth - y, first - 1, last);
                    if (first <= split) states.fillUnchecked(x, first, z, x, split, z, stone);
                    if (split < last) states.fillUnchecked(x, split + 1, z, x, last, z, c.cap);
                }
            } finally {
                section.release();
            }
            section.recalcBlockCounts();
        }
        return chunk;
    }
}
