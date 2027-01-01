package com.yichede.yichederrpg.dimension;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static com.yichede.yichederrpg.dimension.HubIslandGenerator.TOP_Y;

/** Workers read a landscape bound once at level load, never a level, job or neighboring chunk. */
public final class HubChunkGenerator extends FlatLevelSource {
    public static final MapCodec<HubChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i ->
            i.group(FlatLevelGeneratorSettings.CODEC.fieldOf("settings").forGetter(HubChunkGenerator::settings))
                    .apply(i, i.stable(HubChunkGenerator::new)));

    static final int BOTTOM_Y = -64;
    private static final int RADIUS = 150;

    private final ConstantBiome biome;
    private volatile HubLandscape landscape;

    void bindLandscape(boolean cloudCourt, boolean mirror) {
        landscape = cloudCourt ? new HubLandscape(mirror) : null;
    }

    static boolean cloudCourt(net.minecraft.server.level.ServerLevel level) {
        return level.getChunkSource().getGenerator() instanceof HubChunkGenerator hub && hub.landscape != null;
    }

    private HubChunkGenerator(FlatLevelGeneratorSettings settings) {
        super(settings);
        biome = new ConstantBiome(settings.getBiome());
    }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public int getMinY() { return BOTTOM_Y; }
    @Override public int getSpawnHeight(LevelHeightAccessor height) { return TOP_Y + 1; }

    static int radius(int y) {
        double progress = (double) (TOP_Y - y) / (TOP_Y - BOTTOM_Y);
        return Math.max(3, (int) (RADIUS * (1.0 - progress * 0.95)));
    }

    private static int distanceSquared(int x, int z) {
        // Do not wrap distant coordinates into phantom islands.
        if (x < -RADIUS || x > RADIUS || z < -RADIUS || z > RADIUS) return Integer.MAX_VALUE;
        return x * x + z * z;
    }

    static BlockState material(Random random, int y, boolean edge) {
        if (edge) {
            DyeColor color = y >= 50 ? DyeColor.WHITE : y >= 30 ? DyeColor.LIGHT_BLUE
                    : y >= 10 ? DyeColor.BLUE : y >= -10 ? DyeColor.CYAN
                    : y >= -30 ? DyeColor.PURPLE : DyeColor.MAGENTA;
            return Blocks.STAINED_GLASS.pick(color).defaultBlockState();
        }
        if (y == TOP_Y) return Blocks.GRASS_BLOCK.defaultBlockState();
        if (y >= TOP_Y - 3) return Blocks.DIRT.defaultBlockState();
        if (y <= 60 && random.nextDouble() < 0.02) {
            int r = random.nextInt(1000);
            if (r < 20) return Blocks.COAL_ORE.defaultBlockState();
            if (r < 35) return Blocks.IRON_ORE.defaultBlockState();
            if (r < 45) return Blocks.COPPER_ORE.defaultBlockState();
            if (r < 52) return Blocks.GOLD_ORE.defaultBlockState();
            if (r < 57) return Blocks.LAPIS_ORE.defaultBlockState();
            if (r < 62) return Blocks.REDSTONE_ORE.defaultBlockState();
            if (r < 65) return Blocks.DIAMOND_ORE.defaultBlockState();
            if (r < 67) return Blocks.EMERALD_ORE.defaultBlockState();
        }
        return Blocks.STONE.defaultBlockState();
    }

    @Override public CompletableFuture<ChunkAccess> createNoiseBiomes(RandomState state, Blender blender,
            ProtoChunk chunk, PalettedContainerFactory factory) {
        chunk.fillNoiseBiomesFromNoise(factory, biome);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override public CompletableFuture<ChunkAccess> createBiomes(NoiseBiomeResolver resolver, RandomState state,
            ChunkAccess chunk) {
        chunk.fillBiomes(biome);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender,
            RandomState state, StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        HubLandscape scene = landscape;
        if (scene != null) {
            scene.build(chunk, state.seed(), x0, z0);
            return CompletableFuture.completedFuture(chunk);
        }
        if (distanceSquared(Math.clamp(0, x0, x0 + 15), Math.clamp(0, z0, z0 + 15)) > RADIUS * RADIUS) {
            return CompletableFuture.completedFuture(chunk);
        }
        Random random = new Random(state.seed() ^ (x0 * 341873128712L + z0 * 132897987541L));
        if (chunk.getHighestFilledSectionIndex() < 0) {
            chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
            chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        }
        var pos = new BlockPos.MutableBlockPos();
        for (int y = Math.min(TOP_Y, chunk.getMaxY()); y >= Math.max(BOTTOM_Y, chunk.getMinY()); y--) {
            int r = radius(y), outer = r * r, inner = (r - 1) * (r - 1);
            for (int x = Math.max(-r, x0); x <= Math.min(r, x0 + 15); x++) {
                for (int z = Math.max(-r, z0); z <= Math.min(r, z0 + 15); z++) {
                    int d = x * x + z * z;
                    if (d <= outer) chunk.setBlockState(pos.set(x, y, z), material(random, y, d > inner));
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState state) {
        HubLandscape scene = landscape;
        if (scene != null) return scene.column(x, z, height);
        int d = distanceSquared(x, z);
        if (d > RADIUS * RADIUS) return new NoiseColumn(height.getMinY(), 0);
        var column = new NoiseColumn(height.getMinY(), height.getHeight());
        for (int y = Math.min(TOP_Y, height.getMaxY()); y >= Math.max(BOTTOM_Y, height.getMinY()); y--) {
            int r = radius(y);
            if (d > r * r) break;
            column.setSolid(y);
        }
        return column;
    }
}
