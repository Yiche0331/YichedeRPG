package com.yichede.yichederrpg.dungeon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.management.ThreadMXBean;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.Heightmap;

import java.lang.management.ManagementFactory;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipFile;

/** Real 26.4.1 generators. No server, saving, tickets, lighting, structures, features or player simulation. */
public final class DungeonWorldBenchmark {
    private static final ThreadMXBean MEMORY = ManagementFactory.getPlatformMXBean(ThreadMXBean.class);
    private static final int ROUNDS = Integer.getInteger("test.dungeonRounds", 3);
    private static final int DISTANCE = Integer.getInteger("test.dungeonDistance", 10);
    private static volatile long sink;
    private static final boolean HEAP = Boolean.getBoolean("test.dungeonLiveHeap");
    private static volatile List<ProtoChunk> kept;
    private record Version(ChunkGenerator generator, RandomState state) {}
    private record Sample(double ms, double allocatedMiB, long sections, long bytes, long hash, double cpuMs) {}

    private static long cpu() {
        long ns = 0;
        for (long id : MEMORY.getAllThreadIds()) ns += Math.max(0, MEMORY.getThreadCpuTime(id));
        return ns;
    }

    private record Grid(List<ChunkPos> view, List<ChunkPos> noise) {
        static Grid at(int x, int z, int range) {
            var view = new ArrayList<ChunkPos>();
            var halo = new LinkedHashSet<ChunkPos>();
            int cx = x >> 4, cz = z >> 4;
            for (int i = cx - range - 2; i <= cx + range + 2; i++)
                for (int j = cz - range - 2; j <= cz + range + 2; j++) {
                    if (!ChunkTrackingView.isInViewDistance(cx, cz, range, i, j)) continue;
                    view.add(new ChunkPos(i, j));
                    for (int dx = -1; dx <= 1; dx++)
                        for (int dz = -1; dz <= 1; dz++) halo.add(new ChunkPos(i + dx, j + dz));
                }
            if (range == 10 && view.size() != 385) throw new AssertionError("tracking set " + view.size());
            return new Grid(view, List.copyOf(halo));
        }
    }

    public static void main(String[] args) throws Exception {
        if (ROUNDS < 1 || ROUNDS > 15 || DISTANCE < 2 || DISTANCE > 16) throw new IllegalArgumentException();
        Locale.setDefault(Locale.ROOT);
        if (!MEMORY.isThreadAllocatedMemorySupported()) throw new UnsupportedOperationException("JVM allocation counters");
        if (!MEMORY.isThreadAllocatedMemoryEnabled()) MEMORY.setThreadAllocatedMemoryEnabled(true);
        if (!MEMORY.isThreadCpuTimeSupported()) throw new UnsupportedOperationException("JVM CPU counters");
        if (!MEMORY.isThreadCpuTimeEnabled()) MEMORY.setThreadCpuTimeEnabled(true);
        var f = DungeonWorldFixture.boot();
        Path reference = Path.of(System.getProperty("test.baselineJar"));
        try (var baseline = new ZipFile(reference.toFile())) {
            String metadata = read(baseline, "META-INF/neoforge.mods.toml");
            if (!metadata.contains("version = \"1.1.196\"")) throw new AssertionError("1.1.196 reference required");
            compareVault(reference);
            if (Boolean.getBoolean("test.vaultOnly")) return;
            for (String name : List.of("plains", "desert", "ice", "nether", "rift", "end_outer", "end", "herb_realm", "ancient_cave")) {
                String path = "data/yichederrpg/dimension/dungeon_" + name + ".json";
                var old = JsonParser.parseString(read(baseline, path)).getAsJsonObject().getAsJsonObject("generator");
                var current = f.json(name);
                boolean flat = "minecraft:flat".equals(old.get("type").getAsString());
                JsonObject original = current.deepCopy();
                if (flat) {
                    if (!name.equals(original.remove("arena").getAsString())) throw new AssertionError(name);
                    original.addProperty("type", "minecraft:flat");
                } else {
                    original.remove("theme");
                    original.addProperty("type", "minecraft:noise");
                }
                if (!original.equals(old)) throw new AssertionError("reference settings differ: " + name);
                Version a = version(f, f.decode(old)), b = version(f, f.decode(current));
                int x = switch (name) {
                    case "end_outer" -> DungeonTerrainLayout.CENTER_SPACING + 2 * DungeonTerrainLayout.OUTER_SEARCH + 240;
                    case "end" -> -DungeonTerrainLayout.CENTER_SPACING;
                    default -> 0;
                };
                int z = "end_outer".equals(name) ? -160 : 0;
                if ("end_outer".equals(name)) ((DungeonChunkGenerator)b.generator).anchorIsland(x, z);
                int[] radii = flat ? new int[]{0} : new int[]{0, 960, 1023};
                for (int i = 0; i < ("plains".equals(name) ? 3 : 1); i++) {
                    Grid warm = Grid.at(x + 979, z, Math.min(6, DISTANCE));
                    run(f, b, warm);
                    run(f, a, warm);
                }
                for (int radius : radii)
                    compare(f, name, radius, Grid.at(x + radius, z, DISTANCE), a, b);
            }
        }
        System.out.println("PASS: actual generators, isolated cold chunk windows, no server/TPS claim; sink=" + sink);
    }

    /** Compare actual shell edits, including air. Isolate just the previous builder, not Minecraft's registries. */
    private static void compareVault(Path reference) throws Exception {
        String builder = DungeonEncounterLayouts.class.getName();
        try (var loader = new URLClassLoader(new URL[]{reference.toUri().toURL()}, DungeonEncounterLayouts.class.getClassLoader()) {
            @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (!name.equals(builder) && !name.startsWith(builder + "$")) return super.loadClass(name, resolve);
                var found = findLoadedClass(name);
                if (found == null) found = findClass(name);
                if (resolve) resolveClass(found);
                return found;
            }
        }) {
            var method = loader.loadClass(builder).getDeclaredMethod("buildShell", BlockPos.class);
            method.setAccessible(true);
            var before = (List<?>)method.invoke(null, BlockPos.ZERO);
            var after = DungeonEncounterLayouts.buildShell(BlockPos.ZERO);
            if (before.size() != after.size()) throw new AssertionError("changed vault work count");
            int oldBlocks = 0, newBlocks = 0, changed = 0;
            for (int i = 0; i < before.size(); i++) {
                var old = (AncientCaveArenaLayout.Placement)before.get(i);
                var edit = after.get(i);
                if (!old.pos().equals(edit.pos()) || old.flags() != edit.flags())
                    throw new AssertionError("changed vault footprint or edit order at " + i);
                if (!old.state().isAir()) oldBlocks++;
                if (!edit.state().isAir()) newBlocks++;
                if (old.state() != edit.state()) {
                    if (edit.pos().getY() < 7 || edit.state().isAir()) throw new AssertionError("unsafe vault " + edit);
                    changed++;
                }
            }
            if (newBlocks <= oldBlocks) throw new AssertionError("missing vault roof");
            System.out.printf("VAULT edits=%d beforeSolid=%d afterSolid=%d added=%d changed=%d%n",
                    after.size(), oldBlocks, newBlocks, newBlocks - oldBlocks, changed);
        }
    }

    private static String read(ZipFile file, String key) throws Exception {
        try (var in = file.getInputStream(Objects.requireNonNull(file.getEntry(key), key))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Version version(DungeonWorldFixture f, ChunkGenerator generator) {
        return new Version(generator, f.state(generator, DungeonWorldFixture.SEED));
    }

    private static Sample run(DungeonWorldFixture f, Version version, Grid grid) {
        var generator = version.generator;
        var state = version.state;
        long cpuBefore = cpu();
        long allocated = MEMORY.getTotalThreadAllocatedBytes();
        long start = System.nanoTime();
        var chunks = new HashMap<Long, ProtoChunk>();
        for (var pos : grid.noise) {
            var chunk = new ProtoChunk(pos, UpgradeData.EMPTY, f.height, f.palettes, null);
            generator.createNoiseBiomes(state, Blender.empty(), chunk, f.palettes).join();
            chunks.put(pos.pack(), chunk);
        }
        var generated = new ArrayList<ProtoChunk>();
        for (var pos : grid.view) {
            var chunk = chunks.get(pos.pack());
            var neighbors = new net.minecraft.world.level.biome.NoiseBiomeChunk[9];
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                neighbors[4 + dx + 3*dz] = chunks.get(ChunkPos.pack(pos.x()+dx, pos.z()+dz)).getNoiseBiomeChunk();
            generator.createBiomes((qx,qy,qz) -> neighbors[4 + (qx >> 2) - pos.x() + 3*((qz >> 2) - pos.z())]
                    .getNoiseBiome(qx,qy,qz), state, chunk).join();
            chunk.setPersistedStatus(ChunkStatus.BIOMES);
            f.terrain(chunk, generator, state);
            generated.add(chunk);
        }
        double ms = (System.nanoTime() - start) / 1_000_000.0;
        double mib = (MEMORY.getTotalThreadAllocatedBytes() - allocated) / 1048576.0;
        double cpuMs = (cpu() - cpuBefore) / 1_000_000.0;
        long sections = 0, bytes = 0, hash = 1;
        for (var chunk : generated) {
            for (var section : chunk.getSections()) {
                if (!section.hasOnlyAir()) sections++;
                bytes += section.getSerializedSize();
            }
            for (int i = 0; i < 16; i++) hash = 31 * hash + chunk.getHeight(Heightmap.Types.WORLD_SURFACE, i, 15-i);
        }
        sink = sink * 31 + hash;
        if (HEAP) kept = generated;
        return new Sample(ms, mib, sections, bytes, hash, cpuMs);
    }

    // Separate JVM from the timing test: keep the view, drop halo-only chunks, then drop
    // the view as well. This is an estimate of hot ProtoChunk data, not a server's RSS.
    private static long liveHeap() {
        System.gc();
        System.gc();
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }

    private static double releaseView(int count) {
        if (!HEAP) return 0;
        if (kept == null || kept.size() != count) throw new AssertionError("incomplete live view");
        long retained = liveHeap();
        kept = null;
        long released = liveHeap();
        if (retained <= released) throw new AssertionError("no measurable change after releasing live view");
        return (retained - released) / 1048576.0;
    }

    private static void compare(DungeonWorldFixture f, String type, int radius, Grid grid, Version a, Version b) {
        int[] counts = new int[4];
        if (b.generator instanceof DungeonChunkGenerator bounded)
            for (var pos : grid.view) counts[bounded.band(pos).ordinal()]++;
        System.out.printf("WINDOW %s %d view=%d halo=%d bands=%s%n",
                type, radius, grid.view.size(), grid.noise.size(), Arrays.toString(counts));
        for (int i = 0; i < ROUNDS; i++) {
            boolean reverse = ((i + type.length() + radius) & 1) == 1;
            Sample first = run(f, reverse ? b : a, grid);
            double heapFirst = releaseView(grid.view.size());
            Sample second = run(f, reverse ? a : b, grid);
            double heapSecond = releaseView(grid.view.size());
            Sample before = reverse ? second : first, after = reverse ? first : second;
            if (b.generator instanceof ArenaChunkGenerator) {
                if (before.sections >= after.sections || before.hash == after.hash)
                    throw new AssertionError("missing fixed terrain at " + type);
            } else if (radius == 0 && (before.hash != after.hash || before.sections != after.sections || before.bytes != after.bytes))
                throw new AssertionError("interior changed at " + type);
            if (HEAP) {
                System.out.printf("HEAP %s %d %d %.3f %.3f%n", type, radius, i,
                        reverse ? heapSecond : heapFirst, reverse ? heapFirst : heapSecond);
                continue;
            }
            System.out.printf("PAIR %s %d %d %.3f %.3f %.3f %.3f %d %d %d %d %.3f %.3f%n", type, radius, i,
                    before.ms, after.ms, before.allocatedMiB, after.allocatedMiB, before.sections, after.sections,
                    before.bytes, after.bytes, before.cpuMs, after.cpuMs);
        }
    }
}
