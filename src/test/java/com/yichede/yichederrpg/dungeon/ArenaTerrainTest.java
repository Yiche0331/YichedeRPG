package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Compare actual generated protochunks against the complete, ordered flat-world construction plan. */
final class ArenaTerrainTest {
    private ArenaTerrainTest() {}

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    static void verify(DungeonWorldFixture f) throws Exception {
        DungeonWorldFixture.registerArenaBlocks();
        for (var type : List.of(DungeonType.HERB_REALM, DungeonType.ANCIENT_CAVE)) {
            var generator = (ArenaChunkGenerator)f.decode(f.json(type.id));
            BlockPos origin = new BlockPos(0, DungeonManager.SPAWN_PLATFORM_Y, 0);
            require(generator.supports(type, origin), "wrong arena source");
            require(!generator.supports(type, origin.above()) && !generator.supports(type, origin.east())
                    && !generator.supports(type == DungeonType.HERB_REALM
                        ? DungeonType.ANCIENT_CAVE : DungeonType.HERB_REALM, origin), "fallback selection");
            var crops = new HashSet<List<BlockState>>();
            int spacing = DungeonTerrainLayout.CENTER_SPACING;
            int edge = 7079 * spacing;
            int seed = 41;
            for (var spawn : List.of(origin, origin.offset(-spacing, 0, 2 * spacing),
                    origin.offset(edge, 0, -edge), origin.offset(-edge, 0, edge))) {
                verifySite(f, generator, type, spawn, seed++, crops);
            }
            if (type == DungeonType.HERB_REALM) require(crops.size() > 1, "crop selection frozen");
            System.out.println("PASS: " + type + " parallel protochunks, columns, exact final blocks, loaded footprint and per-site state");
        }
    }

    static List<? extends DungeonTemplate.Edit> finish(DungeonType type, BlockPos spawn, Random random) {
        return type == DungeonType.HERB_REALM ? HerbRealmDungeon.populateTerrain(spawn, random)
                : AncientCaveArenaLayout.activateSeals(AncientCaveArenaLayout.centerForSpawn(spawn));
    }

    static List<? extends DungeonTemplate.Edit> legacy(DungeonType type, BlockPos spawn, Random random) {
        return type == DungeonType.HERB_REALM ? HerbRealmDungeon.createPreparationEdits(spawn, random)
                : AncientCaveArenaLayout.createPlacements(AncientCaveArenaLayout.centerForSpawn(spawn));
    }

    private static void apply(Map<BlockPos, BlockState> map, List<? extends DungeonTemplate.Edit> edits) {
        for (var edit : edits) {
            if (edit.state().isAir()) map.remove(edit.pos());
            else map.put(edit.pos(), edit.state());
        }
    }

    private static void verifySite(DungeonWorldFixture f, ArenaChunkGenerator generator, DungeonType type,
                                   BlockPos spawn, long seed, Set<List<BlockState>> crops) {
        var state = f.state(generator, seed);
        var cold = DungeonFootprints.generated(type, spawn, false);
        var ready = DungeonFootprints.generated(type, spawn, true);
        require(cold.chunks().size() == (type == DungeonType.HERB_REALM ? 30 : 8)
                && ready.chunks().size() == 8, "arena load mask " + cold + ready);
        require(cold.chunks().containsAll(ready.chunks()) && ready.hot() == ready.chunks().size(), "entry safety");
        require(new HashSet<>(cold.chunks()).size() == cold.chunks().size(), "duplicate chunk");
        var order = new ArrayList<>(cold.chunks());
        Collections.shuffle(order, new Random(seed));
        List<CompletableFuture<ProtoChunk>> pending = new ArrayList<>();
        for (var pos : order) {
            var chunk = f.prepare(pos, generator, state);
            pending.add(CompletableFuture.supplyAsync(() -> {
                f.terrain(chunk, generator, state);
                return chunk;
            }));
        }
        Map<BlockPos, BlockState> actual = new HashMap<>();
        int marked = 0;
        for (var future : pending) {
            ProtoChunk chunk = future.join();
            var pos = chunk.getPos();
            require(chunk.getNoiseBiomeChunk().getNoiseBiome(pos.x() << 2, 16, pos.z() << 2).is(Biomes.THE_VOID)
                    && chunk.getBiome(pos.getMinBlockX(), 80, pos.getMinBlockZ()).is(Biomes.THE_VOID), "void biome palettes");
            for (var list : chunk.getPostProcessing()) if (list != null) marked += list.size();
            for (int c = 0; c < 256; c++) {
                int x = pos.getMinBlockX() + (c & 15), z = pos.getMinBlockZ() + (c >> 4);
                var column = generator.getBaseColumn(x, z, f.height, state);
                require(column.topBlockY() == chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), "arena height");
                require(chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) == column.topBlockY()
                        && chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z)
                        == chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), "terrain heightmaps");
                for (int s = 0; s < chunk.getSections().length; s++) {
                    if (chunk.getSection(s).hasOnlyAir()) continue;
                    for (int dy = 0; dy < 16; dy++) {
                        var block = chunk.getSection(s).getBlockState(x & 15, dy, z & 15);
                        if (block.isAir()) continue;
                        int y = f.height.getMinY() + s * 16 + dy;
                        require(column.isSolid(y), "missing voxel in base column");
                        require(!block.hasBlockEntity() && block.getFluidState().isEmpty()
                                && !block.is(ModBlocks.DUNGEON_EVENT_CORE.get()), "runtime state in worldgen");
                        actual.put(new BlockPos(x, y, z), block);
                    }
                }
            }
        }
        require(marked > 0, "no neighbour shape updates");
        for (int offset : new int[]{-2048, -1024, 32, 1023, 2048}) {
            var p = spawn.offset(offset, 0, 0);
            var outside = f.build(ChunkPos.containing(p), generator, state);
            require(outside.getHighestFilledSectionIndex() == -1
                    && generator.getBaseColumn(p.getX(), p.getZ(), f.height, state).topBlockY() < f.height.getMinY(),
                    "structure outside envelope");
        }
        var oldRng = new Random(seed);
        var newRng = new Random(seed);
        Map<BlockPos, BlockState> expected = new HashMap<>();
        apply(expected, DungeonSpawnPlatformLayout.create(type, spawn));
        apply(expected, legacy(type, spawn, oldRng));
        var dynamic = finish(type, spawn, newRng);
        require(oldRng.nextLong() == newRng.nextLong(), "random stream changed");
        for (int i = 0; i < dynamic.size(); i++) {
            int index = cold.chunks().indexOf(ChunkPos.containing(dynamic.get(i).pos()));
            require(index >= 0 && index < cold.hot() && cold.lastUse().get(index) > i, "expired dynamic edit");
        }
        apply(actual, dynamic);
        require(expected.equals(actual), "arena differs at " + spawn + ": " + expected.size() + " vs " + actual.size());
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            require(ready.chunks().contains(ChunkPos.containing(spawn.offset(dx, 0, dz))), "landing");
        if (type == DungeonType.HERB_REALM) {
            var carpet = Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.PURPLE);
            require(actual.get(spawn.offset(0, -10, 136)).is(carpet)
                    && !actual.getOrDefault(spawn.offset(0, -10, 48), Blocks.AIR.defaultBlockState()).is(carpet),
                    "return portal or locked gate");
            for (int dz = 0; dz <= 34; dz++) for (int dx = -2; dx <= 2; dx++)
                require(ready.chunks().contains(ChunkPos.containing(spawn.offset(dx, 0, dz))), "entry path");
            var center = HerbRealmDungeon.arenaFloorCenter(spawn);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                require(ready.chunks().contains(ChunkPos.containing(center.offset(dx, 0, dz))), "gatekeeper box");
            crops.add(List.of(actual.get(spawn.offset(-10, -10, 154)), actual.get(spawn.offset(0, -10, 154)),
                    actual.get(spawn.offset(10, -10, 154))));
        } else {
            var center = AncientCaveArenaLayout.centerForSpawn(spawn);
            require(dynamic.size() == 8 && dynamic.stream().filter(p -> p.flags() == 3).count() == 4, "seal updates");
            for (var seal : AncientCaveArenaLayout.sealPositions(center))
                require(actual.get(seal).is(ModBlocks.DUNGEON_EVENT_CORE.get()) && actual.get(seal.above()).is(Blocks.END_ROD), "seal");
            java.util.function.Function<BlockPos, BlockState> read = p -> {
                require(ready.chunks().contains(ChunkPos.containing(p)), "cave probe outside loaded mask");
                return actual.getOrDefault(p, Blocks.AIR.defaultBlockState());
            };
            require(AncientCaveArenaLayout.prepared(read, center), "complete cave must not trigger a rebuild");
            for (var seal : AncientCaveArenaLayout.sealPositions(center)) {
                var saved = actual.remove(seal);
                require(!AncientCaveArenaLayout.prepared(read, center), "missing seal must request repair");
                actual.put(seal, saved);
            }
            actual.remove(center.offset(0, -1, -22));
            require(!AncientCaveArenaLayout.prepared(read, center), "missing entrance must request repair");
            var repairs = DungeonFootprints.encounter(center.getX(), center.getZ(), true, true);
            for (var edit : AncientCaveArenaLayout.createPlacements(center))
                require(repairs.contains(ChunkPos.containing(edit.pos())), "repair footprint incomplete");
            for (int dx = -12; dx <= 12; dx++) for (int dz = -22; dz <= 17; dz++)
                require(ready.chunks().contains(ChunkPos.containing(center.offset(dx, 0, dz))), "event search");
        }
    }
}
