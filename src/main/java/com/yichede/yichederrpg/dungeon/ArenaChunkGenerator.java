package com.yichede.yichederrpg.dungeon;

import com.mojang.serialization.DataResult;
import com.yichede.yichederrpg.dimension.ConstantBiome;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** The original void biome and empty flat terrain, with a fixed shell per arena grid cell. */
public final class ArenaChunkGenerator extends FlatLevelSource {
    public static final MapCodec<ArenaChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            FlatLevelGeneratorSettings.CODEC.validate(ArenaChunkGenerator::voidSettings)
                    .fieldOf("settings").forGetter(ArenaChunkGenerator::settings),
            StringRepresentable.fromEnum(Arena::values).fieldOf("arena").forGetter(g -> g.arena)
    ).apply(i, i.stable(ArenaChunkGenerator::new)));

    private static DataResult<FlatLevelGeneratorSettings> voidSettings(FlatLevelGeneratorSettings settings) {
        if (!settings.getLayersInfo().isEmpty() || !settings.getBiome().is(Biomes.THE_VOID)
                || !settings.structureOverrides().map(set -> set.size() == 0).orElse(false))
            return DataResult.error(() -> "Arena generator requires empty layers, the void and no structures");
        return DataResult.success(settings);
    }

    enum Arena implements StringRepresentable {
        HERB_REALM, ANCIENT_CAVE;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    private final Arena arena;
    private final ArenaBlueprint blueprint;
    private final ConstantBiome biome;

    private ArenaChunkGenerator(FlatLevelGeneratorSettings settings, Arena arena) {
        super(settings);
        this.arena = arena;
        this.biome = new ConstantBiome(settings.getBiome());
        // Compile once during dimension decode, never in the first entry or pool tick.
        this.blueprint = ArenaBlueprint.of(arena == Arena.HERB_REALM ? DungeonType.HERB_REALM : DungeonType.ANCIENT_CAVE);
    }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    boolean supports(DungeonType type, BlockPos spawn) {
        return type.id.equals(arena.getSerializedName()) && ArenaBlueprint.aligned(spawn);
    }

    // All sections, including the halo, have the same void biome. Keep both palettes
    // initialized without upsampling noise or scheduling extra per-chunk futures.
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
        // Like FlatLevelSource, work on the generation worker's own chunk. Never schedule
        // another world read, touch sessions, request neighbouring chunks or retain the region.
        blueprint.build(chunk);
        return CompletableFuture.completedFuture(chunk);
    }

    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState state) {
        return blueprint.column(x, z, height);
    }
}
