package com.yichede.yichederrpg.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;

import java.util.Random;

import static com.yichede.yichederrpg.dimension.HubIslandGenerator.TOP_Y;

/** The four raid fans share the same relief on both sides of the mirror. Only ore depends on world seed. */
final class HubLandscape {
    static final int LIMIT = 196;
    static final int VOID = -128;
    private static final int WATERLINE = TOP_Y - 1;
    private final boolean mirror;

    HubLandscape(boolean mirror) {
        this.mirror = mirror;
    }

    // Holder initialization is lazy: do not construct a scene for legacy worlds or on the level-load event.
    private static final class Dawn { static final HubScenery SCENE = HubScenery.create(false); }
    private static final class Dusk { static final HubScenery SCENE = HubScenery.create(true); }

    private HubScenery scenery() {
        return mirror ? Dusk.SCENE : Dawn.SCENE;
    }

    private record Islet(int x, int z, int rx, int rz, int y, int depth) {}
    private static final Islet[] ISLETS = {
            new Islet(-167, 0, 19, 22, 64, 51), new Islet(168, 0, 20, 16, 64, 44),
            new Islet(0, -169, 18, 21, 64, 46), new Islet(-8, 165, 23, 17, 64, 36),
            new Islet(115, -116, 15, 19, 86, 58), new Islet(-119, -112, 18, 14, 93, 60),
            new Islet(-127, 95, 15, 18, 74, 42), new Islet(103, 119, 14, 14, 77, 47),
            new Islet(81, -146, 9, 8, 69, 29), new Islet(-82, -134, 8, 9, 77, 31),
            new Islet(146, -77, 8, 7, 64, 24), new Islet(-145, 59, 7, 9, 87, 25),
            new Islet(137, 77, 8, 10, 59, 29), new Islet(-64, 144, 12, 10, 62, 34),
            new Islet(47, 156, 6, 7, 79, 22), new Islet(-156, -61, 12, 8, 58, 30)
    };

    record Rock(int bottom, int top, boolean water, int stratum) {
        static final Rock EMPTY = new Rock(VOID, VOID, false, 0);
        int surface() { return water ? WATERLINE : top; }
    }

    static int hash(int x, int z, int salt) {
        int h = x * 0x178ba19b ^ z * 0x654b0269 ^ salt * 0x9e3779b9;
        h = (h ^ h >>> 16) * 0x7feb352d;
        h = (h ^ h >>> 15) * 0x846ca68b;
        return h ^ h >>> 16;
    }

    private static double ease(double v) {
        v = Math.clamp(v, 0, 1);
        return v * v * (3 - 2 * v);
    }

    private static double noise(int x, int z, int width, int salt) {
        int u = Math.floorDiv(x, width), v = Math.floorDiv(z, width);
        double t = ease((double) (x - u * width) / width), s = ease((double) (z - v * width) / width);
        double a = (1 - t) * hash(u, v, salt) + t * hash(u + 1, v, salt);
        double b = (1 - t) * hash(u, v + 1, salt) + t * hash(u + 1, v + 1, salt);
        return ((1 - s) * a + s * b) / 2147483648.0;
    }

    private static double hill(int dx, int dz, int rx, int rz) {
        double x = dx / (double) rx, z = dz / (double) rz;
        return Math.max(0, 1 - Math.sqrt(x * x + z * z));
    }

    private static double peak(int x, int z) {
        double nw = Math.max(51 * hill(x + 70, z + 74, 31, 37), 31 * hill(x + 50, z + 85, 19, 30));
        double ne = Math.max(30 * hill(x - 79, z + 69, 34, 25), 44 * hill(x - 62, z + 87, 20, 29));
        double sw = Math.max(23 * hill(x + 86, z - 55, 25, 28), 35 * hill(x + 68, z - 83, 27, 19));
        double se = Math.max(28 * hill(x - 78, z - 65, 28, 30), 13 * hill(x - 49, z - 81, 20, 22));
        return Math.max(Math.max(nw, ne), Math.max(sw, se));
    }

    // Central services, four fallback positions, twin switchbacks, expedition plots and the tree nursery.
    static boolean levelGround(int x, int z) {
        int ax = Math.abs(x), az = Math.abs(z);
        return ax <= 20 && z >= -82 && z <= 23 || az <= 9 || ax <= 11
                || x >= 17 && x <= 78 && z >= -43 && z <= -7
                || x >= 14 && x <= 44 && z >= -77 && z <= -42
                || ax <= 38 && z >= 20 && z <= 87
                || x >= -75 && x <= -15 && z >= -37 && z <= -25
                // Keep slopes and tree roots out of the lake pavilion, its pier and both curved walks.
                // Lake basins are resolved before these dry-ground reservations.
                || x >= -62 && x <= -48 && z >= -62 && z <= -48
                || x >= -58 && x <= -52 && z >= -50 && z <= -36
                || ax >= 32 && ax <= 50 && z >= 6 && z <= 41;
    }

    static int gardenWalkX(int z) {
        return 43 + (int) Math.round(4 * Math.sin(Math.max(0, z - 14) * 0.16));
    }

    static Rock rock(int x, int z) {
        if (x < -LIMIT || x > LIMIT || z < -LIMIT || z > LIMIT) return Rock.EMPTY;
        int ax = Math.abs(x), az = Math.abs(z);
        double radius = Math.sqrt(x * x + z * z);
        double folds = noise(x, z, 9, 14), grain = noise(x, z, 4, 31);
        int strata = (int) Math.round(4 * folds + 7 * noise(x, z, 23, 37) + grain);
        double shore = 121 + noise(x, z, 29, 3) * 10 + folds * 5 + grain * 2;
        // Include the whole annulus sampled by RaidSpawnPlan, including the +/-6 jitter.
        int narrow = Math.min(ax, az);
        shore = Math.max(shore, 131 - 0.8 * Math.max(0, narrow - 43) + 3 * folds);
        double inland = shore - radius;
        if (inland < 0) {
            for (Islet island : ISLETS) {
                int dx = x - island.x, dz = z - island.z;
                if (Math.abs(dx) > island.rx + 3 || Math.abs(dz) > island.rz + 3) continue;
                double land = hill(dx, dz, island.rx, island.rz);
                if (land <= Math.max(0, folds * 0.13 + grain * 0.08)) continue;
                int top = island.y + (land > 0.35 || az < 6 || ax < 6 ? 0 : (int) Math.round(2 * folds + grain));
                int bottom = island.y - 6 - (int) ((land * 0.85 + 0.12 * Math.abs(folds)) * island.depth + grain * 2);
                return new Rock(bottom, top, false, strata);
            }
            return Rock.EMPTY;
        }

        double spine = Math.max(31 * hill(x + 48, z - 36, 17, 26), 37 * hill(x - 54, z + 55, 21, 17));
        double roots = 99 * Math.pow(inland / shore, 1.43) + 10 * noise(x, z, 18, 17) + spine;
        int bottom = Math.max(HubChunkGenerator.BOTTOM_Y, 53 - (int) Math.max(0, roots + folds * 8 + grain * 5
                + 28 * hill(x + 4, z + 7, 19, 25)));

        double ripple = noise(x, z, 18, 51) * 3 + folds * 1.45 + grain * 0.6;
        // Three closed, shallow tarns. No waterfalls into the void or fluid work outside their shores.
        double lake = Math.max(Math.max(hill(x + 50, z - 19, 16, 10), hill(x + 55, z - 28, 17, 15)),
                Math.max(hill(x - 56, z - 28, 18, 18), hill(x + 43, z + 55, 15, 13)));
        if (lake > 0.02 && lake + 0.08 * folds + 0.06 * grain > 0.14) {
            return new Rock(bottom, 62 - (int) (lake * 1.85), true, strata);
        }
        if (levelGround(x, z)) return new Rock(bottom, TOP_Y, false, strata);
        double ridge = peak(x, z);
        double rise = Math.max(0, ripple + 1.5) * ease((narrow - 10) / 16.0);
        if (ridge > 0) rise += Math.max(0, ridge + 4 * folds + 2 * grain) * ease(ridge / 6);
        if (narrow <= 43 && radius >= 82) rise = Math.min(4, rise);
        rise *= ease(1 - 2 * lake);
        rise *= ease((shore - radius) / 9);
        // Feather the grade into paved and cultivated ground instead of cutting terraced boxes.
        if (rise > 0) {
            for (int step = 1; step <= 8; step++) {
                if (levelGround(x - step, z) || levelGround(x + step, z)
                        || levelGround(x, z - step) || levelGround(x, z + step)) {
                    rise *= ease(step / 9.0);
                    break;
                }
            }
        }
        return new Rock(bottom, TOP_Y + (int) Math.round(rise), false, strata);
    }

    private Block skin(Rock rock, int x, int z, int y) {
        int top = rock.top(), salt = hash(x, z, 64) & 31;
        if (rock.water()) return salt < 6 ? Blocks.CLAY : salt < 22 ? Blocks.TUFF : Blocks.ANDESITE;
        if (top >= 79 && rock.stratum() + top > 81 && salt < 27) {
            if (top > 98 && salt < 21) return Blocks.CALCITE;
            return salt < 17 ? Blocks.ANDESITE : Blocks.TUFF;
        }
        if (y < top) return Blocks.DIRT;
        if (levelGround(x, z)) return Blocks.GRASS_BLOCK;
        if (salt < 3 && rock.stratum() < -2) return mirror ? Blocks.PALE_MOSS_BLOCK : Blocks.MOSS_BLOCK;
        return salt == 7 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK;
    }

    private BlockState block(Rock rock, Random random, int x, int y, int z) {
        if (y > rock.top()) return Blocks.WATER.defaultBlockState();
        if (y > rock.top() - 4) return skin(rock, x, z, y).defaultBlockState();
        if (y <= 60) {
            BlockState ore = HubChunkGenerator.material(random, y, false);
            if (!ore.is(Blocks.STONE)) return ore;
        }
        int band = y - rock.stratum();
        if (band > 55) return (band > 60 ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState();
        if (band == 38 || band == 39 || band == 13) {
            if ((hash(x >> 3, z >> 3, 709) & 7) == 0)
                return (mirror ? Blocks.AMETHYST_BLOCK : Blocks.PRISMARINE).defaultBlockState();
            return Blocks.CALCITE.defaultBlockState();
        }
        if (band < -6) return Blocks.SMOOTH_BASALT.defaultBlockState();
        if (band < 15) return Blocks.DEEPSLATE.defaultBlockState();
        if (band < 28 || band > 49) return Blocks.TUFF.defaultBlockState();
        return Blocks.STONE.defaultBlockState();
    }

    void build(ChunkAccess chunk, long seed, int x0, int z0) {
        if (x0 > LIMIT || z0 > LIMIT || x0 + 15 < -LIMIT || z0 + 15 < -LIMIT) return;
        if (chunk.getHighestFilledSectionIndex() < 0) {
            chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
            chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        }
        Random random = new Random(seed ^ (x0 * 341873128712L + z0 * 132897987541L));
        var pos = new BlockPos.MutableBlockPos();
        for (int z = z0; z < z0 + 16; z++) {
            for (int x = x0; x < x0 + 16; x++) {
                Rock rock = rock(x, z);
                if (rock == Rock.EMPTY) continue;
                int bottom = Math.max(chunk.getMinY(), rock.bottom());
                for (int y = Math.min(chunk.getMaxY(), rock.surface()); y >= bottom; y--) {
                    chunk.setBlockState(pos.set(x, y, z), block(rock, random, x, y, z));
                }
            }
        }
        scenery().write(chunk, x0, z0, pos);
    }

    NoiseColumn column(int x, int z, LevelHeightAccessor height) {
        if (x < -LIMIT || x > LIMIT || z < -LIMIT || z > LIMIT) return new NoiseColumn(height.getMinY(), 0);
        Rock rock = rock(x, z);
        var result = new NoiseColumn(height.getMinY(), height.getHeight());
        if (rock != Rock.EMPTY) {
            for (int y = Math.max(rock.bottom(), height.getMinY()); y <= Math.min(rock.surface(), height.getMaxY()); y++) {
                if (y > rock.top()) result.setFluid(y, Blocks.WATER.defaultBlockState());
                else result.setSolid(y);
            }
        }
        scenery().column(result, x, z, height);
        return result;
    }
}
