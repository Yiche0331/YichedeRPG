package com.yichede.yichederrpg.dungeon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.management.ThreadMXBean;
import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.RandomState;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.zip.ZipFile;

/** Compare actual 26.4.1 protochunks plus ordered edits, not disk IO, lighting, entity updates or server ticks. */
public final class ArenaTerrainBenchmark {
    private static final ThreadMXBean MEMORY = ManagementFactory.getPlatformMXBean(ThreadMXBean.class);
    private static final int ROUNDS = Integer.getInteger("test.arenaRounds", 20);
    private static final int WARMUP = 24;

    private record Source(ChunkGenerator generator, RandomState noise, boolean generated) {}

    private static JsonObject original(ZipFile jar, DungeonType type) throws Exception {
        var entry = jar.getEntry("data/yichederrpg/dimension/dungeon_" + type.id + ".json");
        try (var data = jar.getInputStream(entry)) {
            return JsonParser.parseString(new String(data.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("generator");
        }
    }

    private static final class Site {
        final Long2ObjectOpenHashMap<ProtoChunk> chunks = new Long2ObjectOpenHashMap<>();
        int steps, writes;

        private BlockState read(BlockPos p) { return chunks.get(ChunkPos.pack(p)).getBlockState(p); }

        private void write(BlockPos p, BlockState state, int flags) {
            chunks.get(ChunkPos.pack(p)).setBlockState(p, state, flags);
            writes++;
        }

        private void apply(List<? extends DungeonTemplate.Edit> edits) {
            steps += edits.size();
            int i = 0;
            while (i < edits.size()) i = DungeonTemplate.applySlice(edits, i, 180, this::read, this::write);
        }

        // Outside the timed section. Ignore empty padding and map iteration order.
        private long fingerprint() {
            long result = 0;
            for (var chunk : chunks.values()) {
                long hash = chunk.getPos().pack();
                boolean empty = true;
                for (int i = 0; i < chunk.getSections().length; i++) {
                    var section = chunk.getSection(i);
                    if (section.hasOnlyAir()) continue;
                    empty = false;
                    hash = 31 * hash + i;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                        hash = 31 * hash + System.identityHashCode(section.getBlockState(x, y, z));
                }
                if (!empty) result += hash;
            }
            return result;
        }
    }

    private static long sample(DungeonWorldFixture f, DungeonType type, Source source, BlockPos origin,
                               List<ChunkPos> mask, boolean shared, int round) {
        var random = new Random(127L + round);
        // Include worker allocations: vanilla flat may delegate biome work to a pool.
        long heap = MEMORY.getTotalThreadAllocatedBytes();
        long start = System.nanoTime();
        var site = new Site();
        for (var p : mask) site.chunks.put(p.pack(), f.build(p, source.generator, source.noise));
        long generated = System.nanoTime();
        long genBytes = MEMORY.getTotalThreadAllocatedBytes() - heap;
        if (source.generated) site.apply(ArenaTerrainTest.finish(type, origin, random));
        else {
            site.apply(DungeonSpawnPlatformLayout.create(type, origin));
            site.apply(ArenaTerrainTest.legacy(type, origin, random));
        }
        long done = System.nanoTime();
        long bytes = MEMORY.getTotalThreadAllocatedBytes() - heap;
        if (genBytes < 0 || bytes < genBytes) throw new AssertionError("invalid JVM counters");
        if (round >= 0) System.out.printf(Locale.ROOT,
                "SITE %s %s %s %d %d %d %d %d %d %d %d %d%n", type.id, shared ? "equal" : "actual",
                source.generated ? "arena" : "flat", round, mask.size(), site.steps, site.writes,
                generated - start, done - generated, done - start, genBytes, bytes);
        return site.fingerprint();
    }

    public static void main(String[] args) throws Exception {
        if (ROUNDS < 1 || ROUNDS > 150) throw new IllegalArgumentException("arenaRounds must be 1..150");
        if (!MEMORY.isThreadAllocatedMemoryEnabled()) MEMORY.setThreadAllocatedMemoryEnabled(true);
        var f = DungeonWorldFixture.boot();
        DungeonWorldFixture.registerArenaBlocks();
        try (var jar = new ZipFile(Path.of(System.getProperty("test.baselineJar")).toFile())) {
            try (var data = jar.getInputStream(jar.getEntry("META-INF/neoforge.mods.toml"))) {
                if (!new String(data.readAllBytes(), StandardCharsets.UTF_8).contains("version = \"1.1.200\""))
                    throw new IllegalArgumentException("1.1.200 reference required");
            }
            for (var type : List.of(DungeonType.HERB_REALM, DungeonType.ANCIENT_CAVE)) {
                var reference = original(jar, type);
                var current = f.json(type.id);
                if (!reference.get("type").getAsString().equals("minecraft:flat")
                        || !reference.get("settings").equals(current.get("settings"))) throw new AssertionError(type);
                var old = f.decode(reference);
                long begin = System.nanoTime();
                var plan = ArenaBlueprint.of(type);
                long firstUse = System.nanoTime() - begin;
                System.out.printf("COMPILE %s %d %d%n", type.id, firstUse, plan.footprint().size());
                var revised = (ArenaChunkGenerator)f.decode(current);
                var a = new Source(old, f.state(old, 17), false);
                var b = new Source(revised, f.state(revised, 17), true);
                for (int i = -WARMUP; i < ROUNDS; i++) {
                    var center = DungeonTerrainLayout.at(i + WARMUP, DungeonTerrainLayout.CENTER_SPACING);
                    var origin = new BlockPos(center.x(), DungeonManager.SPAWN_PLATFORM_Y, center.z());
                    if (!revised.supports(type, origin)) throw new AssertionError("bad site");
                    var before = DungeonFootprints.entry(type, origin, false).chunks();
                    var after = DungeonFootprints.generated(type, origin, false).chunks();
                    if (!before.containsAll(after)) throw new AssertionError("arena outside original mask");
                    for (int j = 0; j < 2; j++) {
                        boolean shared = ((i + j) & 1) == 0;
                        boolean reverse = ((i + (i >> 1) + j) & 1) != 0;
                        var mask = shared ? before : after;
                        long first = sample(f, type, reverse ? b : a, origin, reverse ? mask : before, shared, i);
                        long second = sample(f, type, reverse ? a : b, origin, reverse ? before : mask, shared, i);
                        if (first != second) throw new AssertionError("block mismatch at " + origin + " for " + type);
                    }
                }
            }
        }
        System.out.println("PASS: paired protochunks and ordered edit slices; no server or client launched");
    }
}
