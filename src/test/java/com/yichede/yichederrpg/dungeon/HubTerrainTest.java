package com.yichede.yichederrpg.dungeon;

import com.google.gson.JsonParser;
import com.yichede.yichederrpg.dimension.HubChunkGenerator;
import com.yichede.yichederrpg.dimension.HubIslandSavedData;
import com.yichede.yichederrpg.dimension.HubLandscapeTest;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;

final class HubTerrainTest {
    static void verify(DungeonWorldFixture fixture) throws Exception {
        for (String id : new String[]{"rpg_hub", "rpg_hub_mirror"}) {
            var path = DungeonWorldFixture.DIMENSIONS.resolve(id + ".json");
            var json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            var generator = json.getAsJsonObject("generator");
            var settings = generator.getAsJsonObject("settings");
            check(("yichederrpg:" + id).equals(json.get("type").getAsString()), "wrong hub dimension");
            check(settings.get("biome").getAsString().equals("yichederrpg:rpg_hub"), "wrong hub biome");
            // Only this vanilla registry fixture lacks the mod biome. Server tests use the actual biome.
            settings.addProperty("biome", "minecraft:plains");
            var gen = fixture.decode(generator);
            check(gen instanceof HubChunkGenerator, "wrong generator");
            var state = fixture.state(gen, DungeonWorldFixture.SEED);
            var center = fixture.build(new ChunkPos(0, 0), gen, state);
            var cursor = new BlockPos.MutableBlockPos();
            check(center.getBlockState(cursor.set(0, 64, 0)).is(Blocks.GRASS_BLOCK), "surface");
            check(center.getBlockState(cursor.set(0, 65, 0)).isAir(), "clear above island");
            check(center.getBlockState(cursor.set(0, 61, 0)).is(Blocks.DIRT), "dirt");
            check(center.getBlockState(cursor.set(0, -65, 0)).isAir(), "void below");
            check(!center.getBlockState(cursor.set(0, -64, 0)).isAir(), "tip");
            check(center.getBlockState(cursor.set(7, -64, 0)).is(Blocks.STAINED_GLASS.pick(DyeColor.MAGENTA)), "tip edge");
            var repeat = fixture.build(new ChunkPos(0, 0), gen, state);
            var other = fixture.build(new ChunkPos(0, 0), gen, fixture.state(gen, DungeonWorldFixture.SEED + 1));
            int ores = 0, changes = 0;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    for (int y = -64; y <= 64; y++) {
                        cursor.set(x, y, z);
                        var block = center.getBlockState(cursor);
                        int r = Math.max(3, (int) (150 * (1.0 - ((64 - y) / 128.0) * 0.95)));
                        check(block.isAir() == (x * x + z * z > r * r), "foundation radius");
                        check(block == repeat.getBlockState(cursor), "order-dependent terrain");
                        if (y <= 60 && x * x + z * z <= (r - 1) * (r - 1) && !block.is(Blocks.STONE)) ores++;
                        if (block != other.getBlockState(cursor)) changes++;
                    }
                }
            }
            check(ores > 0 && changes > 0, "seeded ore distribution");

            for (int x : new int[]{-150, -149, -1, 149, 150, 151, 16_777_216}) {
                var chunk = fixture.build(new ChunkPos(x >> 4, 0), gen, state);
                var surface = chunk.getBlockState(cursor.set(x, 64, 0));
                if (Math.abs(x) < 150) check(surface.is(Blocks.GRASS_BLOCK), "grass at " + x);
                else if (Math.abs(x) == 150) check(surface.is(Blocks.STAINED_GLASS.pick(DyeColor.WHITE)), "edge " + x);
                else check(surface.isAir(), "void " + x);
                var column = gen.getBaseColumn(x, 0, fixture.height, state);
                check(column.topBlockY() == chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, 0), "height at " + x);
            }
            HubLandscapeTest.verify((HubChunkGenerator) gen, fixture.height, state, fixture.registries,
                    id.endsWith("_mirror"), (x, z) -> fixture.build(new ChunkPos(x, z), gen, state));
        }
        var saved = new HubIslandSavedData();
        saved.startGeneration(3, 64);
        saved.setStructureCursor(1345);
        var tag = saved.save(new CompoundTag(), fixture.registries);
        var resumed = HubIslandSavedData.load(tag, fixture.registries);
        check(resumed.structureCursor() == 1345 && resumed.generationPhase() == 3, "resume hall");
        resumed.setGenerationPhase(4);
        check(resumed.structureCursor() == 0, "phase reset");
        tag.remove("structureCursor");
        var legacy = HubIslandSavedData.load(tag, fixture.registries);
        check(legacy.structureCursor() == 0 && legacy.generationPhase() == 3, "legacy saved phase");
        legacy.setStructureCursor(123);
        legacy.markGenerated(34);
        check(!legacy.isGenerationInProgress() && legacy.isGeneratedAtLeast(34) && legacy.structureCursor() == 0,
                "completion marker");
        System.out.println("PASS: both hub generators, void, ore seed, shape and saved construction progress");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
