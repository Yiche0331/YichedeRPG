package com.yichede.yichederrpg.dungeon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Util;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static com.yichede.yichederrpg.dungeon.DungeonBounds.*;

/** Keep vanilla noise state and chunk dependencies, but avoid generating a second wilderness outside play. */
public final class DungeonChunkGenerator extends NoiseBasedChunkGenerator {
    public static final MapCodec<DungeonChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(DungeonChunkGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(DungeonChunkGenerator::generatorSettings),
            StringRepresentable.fromEnum(Theme::values).fieldOf("theme").forGetter(g -> g.theme)
    ).apply(instance, instance.stable(DungeonChunkGenerator::new)));

    private final Theme theme;
    private final DungeonBounds bounds;
    private final ConstantBiome exterior;

    DungeonChunkGenerator(BiomeSource source, Holder<NoiseGeneratorSettings> settings, Theme theme) {
        super(source, settings);
        this.theme = theme;
        this.bounds = new DungeonBounds(theme);
        // Only empty chunks can substitute a deterministic representative biome. Never leave
        // noise biome data null: contiguous chunks still upscale it and serialize palettes.
        this.exterior = new ConstantBiome(source.possibleBiomes().stream()
                .min(Comparator.<Holder<Biome>, Boolean>comparing(b -> theme == Theme.END && !b.is(net.minecraft.world.level.biome.Biomes.THE_END))
                        .thenComparing(Holder::getRegisteredName)).orElseThrow());
    }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    // A data-pack registry can outlive an integrated server. Do not store selected island
    // coordinates on its template, or reuse them if that same registry opens another level.
    DungeonChunkGenerator forLevel() {
        return theme == Theme.END_OUTER ? new DungeonChunkGenerator(getBiomeSource(), generatorSettings(), theme) : this;
    }

    void anchorIsland(int x, int z) { bounds.anchorIsland(x, z); }

    Band band(ChunkPos pos) { return bounds.band(pos); }

    // The nest is generated wholly from its own frame; never sample the vanilla End's origin-dependent islands.
    private static boolean closeToArena(Frame f, ChunkPos p) {
        return Math.abs(p.getMinBlockX() + 8 - f.x()) <= DragonArena.EXTENT + 8
                && Math.abs(p.getMinBlockZ() + 8 - f.z()) <= DragonArena.EXTENT + 8;
    }

    private record ConstantBiome(Holder<Biome> biome) implements BiomeResolver, NoiseBiomeResolver {
        @Override public Holder<Biome> getBiome(int x, int y, int z) { return biome; }
        @Override public Holder<Biome> getNoiseBiome(int x, int y, int z) { return biome; }
        @Override public PalettedContainer<Holder<Biome>> fillSection(PalettedContainerRO<Holder<Biome>> old,
                                                                      int x, int y, int z) {
            return old.recreate(biome, 0);
        }
    }

    @Override public CompletableFuture<ChunkAccess> createNoiseBiomes(RandomState state, Blender blender,
            ProtoChunk chunk, PalettedContainerFactory factory) {
        if (theme != Theme.END && band(chunk.getPos()) != Band.VOID) return super.createNoiseBiomes(state, blender, chunk, factory);
        chunk.fillNoiseBiomesFromNoise(factory, exterior);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override public CompletableFuture<ChunkAccess> createBiomes(NoiseBiomeResolver resolver, RandomState state,
                                                                 ChunkAccess chunk) {
        if (theme != Theme.END && band(chunk.getPos()) != Band.VOID) return super.createBiomes(resolver, state, chunk);
        chunk.fillBiomes(exterior);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override public CompletableFuture<ChunkAccess> buildTerrain(ChunkAccess chunk, Blender blender, RandomState state,
            StructureManager structures, WorldGenRegion region, Set<Holder<Biome>> biomes) {
        ChunkPos pos = chunk.getPos();
        Frame frame = bounds.at(pos.getMinBlockX(), pos.getMinBlockZ());
        if (theme == Theme.END) {
            if (closeToArena(frame, pos))
                return CompletableFuture.supplyAsync(() -> DragonArena.at(state.seed(), frame.x(), frame.z()).build(chunk),
                        Util.backgroundExecutor().forName("dragonNest"));
            if (frame.band(pos) == Band.INTERIOR || frame.band(pos) == Band.VOID)
                return CompletableFuture.completedFuture(chunk);
            return CompletableFuture.supplyAsync(() -> DungeonRim.build(chunk, frame, theme, state.seed(), getMinY(),
                    frame.band(pos) == Band.CROSSING), Util.backgroundExecutor().forName("dragonRim"));
        }
        return switch (frame.band(pos)) {
            case INTERIOR -> super.buildTerrain(chunk, blender, state, structures, region, biomes);
            case CROSSING -> super.buildTerrain(chunk, blender, state, structures, region, biomes)
                    .thenApply(result -> DungeonRim.build(result, frame, theme, state.seed(), getMinY(), true));
            case RIM -> CompletableFuture.supplyAsync(() -> DungeonRim.build(chunk, frame, theme, state.seed(), getMinY(), false),
                    Util.backgroundExecutor().forName("dungeonRim"));
            case VOID -> CompletableFuture.completedFuture(chunk);
        };
    }

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState state) {
        Frame frame = bounds.at(x, z);
        double distance = frame.distance(x, z);
        if (theme == Theme.END && distance < TRANSITION) {
            if (distance > DragonArena.EXTENT + 1) return new NoiseColumn(height.getMinY(), height.getHeight());
            return DragonArena.at(state.seed(), frame.x(), frame.z()).base(x, z, height);
        }
        if (distance < TRANSITION) return super.getBaseColumn(x, z, height, state);
        NoiseColumn natural = distance < BLEND_END && theme != Theme.END && theme != Theme.END_OUTER
                ? super.getBaseColumn(x, z, height, state) : null;
        return DungeonRim.base(theme, state.seed(), x, z, distance, height, getMinY(), natural);
    }

    // No new starts, decoration or initial mobs in the transition. Vanilla's feature write radius
    // is one chunk; even diagonal spill stays in the transition and cannot reach the buffer.
    @Override public CompletableFuture<ChunkAccess> createStructures(HolderGetter.Provider registries,
            ChunkGeneratorStructureState state, StructureManager structures, ChunkAccess chunk,
            StructureTemplateManager templates, ResourceKey<Level> level) {
        return theme != Theme.END && band(chunk.getPos()) == Band.INTERIOR
                ? super.createStructures(registries, state, structures, chunk, templates, level)
                : CompletableFuture.completedFuture(chunk);
    }

    @Override public void createReferences(WorldGenLevel level, StructureManager structures, ChunkAccess chunk) {
        if (theme != Theme.END && band(chunk.getPos()) == Band.INTERIOR) super.createReferences(level, structures, chunk);
    }

    @Override public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (theme != Theme.END && band(chunk.getPos()) == Band.INTERIOR) super.applyBiomeDecoration(level, chunk, structures);
    }

    private static final WeightedList<MobSpawnSettings.SpawnerData> NO_SPAWNS = WeightedList.of();

    @Override public WeightedList<MobSpawnSettings.SpawnerData> getMobsAt(Level level, StructureManager structures,
            MobCategory category, BlockPos pos) {
        Frame center = bounds.at(pos.getX(), pos.getZ());
        double x = pos.getX() + .5 - center.x(), z = pos.getZ() + .5 - center.z();
        if (x * x + z * z > DungeonTerrainLayout.RADIUS * DungeonTerrainLayout.RADIUS) return NO_SPAWNS;
        return super.getMobsAt(level, structures, category, pos);
    }

    @Override public void spawnOriginalMobs(WorldGenRegion region) {
        if (theme != Theme.END && band(region.getCenter()) == Band.INTERIOR) super.spawnOriginalMobs(region);
    }
}
