package com.yichede.yichederrpg.dungeon;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.IdMapper;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.Strategy;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.function.Predicate;

/** Fresh JVM. No level, player, save, game renderer, server, or network. */
final class DungeonWorldFixture {
    static final Path DIMENSIONS = Path.of("build/resources/main/data/yichederrpg/dimension");
    static final long SEED = 0x1d0726a4L;
    final LevelHeightAccessor height = LevelHeightAccessor.create(-80, 416);
    final HolderLookup.Provider registries;
    final RegistryOps<JsonElement> ops;
    final PalettedContainerFactory palettes;
    final StructureManager emptyStructures = new StructureManager(null, null, null) {
        @Override public List<StructureStart> startsForStructure(int x, int z, Predicate<Structure> predicate) {
            return List.of();
        }
    };

    static DungeonWorldFixture boot() throws Exception {
        MaintenanceRegressionTest.bootstrapRegistries();
        var unfreeze = MappedRegistry.class.getDeclaredMethod("unfreeze", boolean.class);
        unfreeze.setAccessible(true);
        unfreeze.invoke(BuiltInRegistries.CHUNK_GENERATOR, false);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, "yichederrpg:bounded_dungeon", DungeonChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, "yichederrpg:arena_dungeon", ArenaChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, "yichederrpg:hub_island",
                com.yichede.yichederrpg.dimension.HubChunkGenerator.CODEC);
        return new DungeonWorldFixture();
    }

    static void registerArenaBlocks() throws Exception {
        var unfreeze = MappedRegistry.class.getDeclaredMethod("unfreeze", boolean.class);
        unfreeze.setAccessible(true);
        // Rebind the registry's existing tags, including the newly registered test blocks.
        // ProtoChunk updates MOTION_BLOCKING_NO_LEAVES after the terrain phase.
        unfreeze.invoke(BuiltInRegistries.BLOCK, true);
        DungeonTemplateTest.registerHerbs();
        com.yichede.yichederrpg.warship.DungeonTerrainRemakeRegressionTest.registerEventCore();
        BuiltInRegistries.BLOCK.freeze();
    }

    private DungeonWorldFixture() {
        registries = VanillaRegistries.createWorldLookup();
        ops = registries.createSerializationContext(JsonOps.INSTANCE);
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        var ids = new IdMapper<Holder<Biome>>();
        biomes.listElements().forEach(ids::add);
        var blocks = Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY);
        var noise = Strategy.createForNoiseBiomes(ids);
        var full = Strategy.createForBiomes(ids);
        var air = Blocks.AIR.defaultBlockState();
        var plains = biomes.getOrThrow(Biomes.PLAINS);
        palettes = new PalettedContainerFactory(blocks, air, PalettedContainer.codecRW(BlockState.CODEC, blocks, air),
                plains, noise, PalettedContainer.codecRO(Biome.CODEC, noise, plains),
                full, PalettedContainer.codecRO(Biome.CODEC, full, plains));
    }

    JsonObject json(String name) throws Exception {
        return JsonParser.parseString(Files.readString(DIMENSIONS.resolve("dungeon_" + name + ".json")))
                .getAsJsonObject().getAsJsonObject("generator");
    }

    ChunkGenerator decode(JsonObject generator) {
        return ChunkGenerator.CODEC.parse(ops, generator).getOrThrow();
    }

    RandomState state(ChunkGenerator generator, long seed) {
        return RandomState.createForGenerator(registries.lookupOrThrow(Registries.NOISE), seed, generator, height);
    }

    ProtoChunk prepare(ChunkPos pos, ChunkGenerator generator, RandomState state) {
        var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, height, palettes, null);
        generator.createNoiseBiomes(state, Blender.empty(), chunk, palettes).join();
        generator.createBiomes(chunk.getNoiseBiomeChunk()::getNoiseBiome, state, chunk).join();
        chunk.setPersistedStatus(ChunkStatus.BIOMES);
        return chunk;
    }

    void terrain(ProtoChunk chunk, ChunkGenerator generator, RandomState state) {
        var biomes = chunk.collectBiomesInPalette(new HashSet<>());
        // Vanilla provides a null-region carver path for standalone generation.
        if (generator.buildTerrain(chunk, Blender.empty(), state, emptyStructures, null, biomes).join() != chunk)
            throw new AssertionError("terrain replaced its protochunk");
        Heightmap.primeHeightmaps(chunk, ChunkStatus.FINAL_HEIGHTMAPS);
        Heightmap.copyHeightmap(chunk, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.WORLD_SURFACE_WG);
        Heightmap.copyHeightmap(chunk, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.OCEAN_FLOOR_WG);
        chunk.setPersistedStatus(ChunkStatus.TERRAIN);
    }

    ProtoChunk build(ChunkPos pos, ChunkGenerator generator, RandomState state) {
        var chunk = prepare(pos, generator, state);
        terrain(chunk, generator, state);
        return chunk;
    }
}
