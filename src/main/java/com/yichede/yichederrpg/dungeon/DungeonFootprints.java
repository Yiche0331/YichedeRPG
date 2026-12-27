package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Immutable offsets, never worlds, tickets, edits, seeds or absolute instance coordinates.
 * At most 9 types x 2 uses x 256 horizontal alignments, plus two generated arenas x two uses. */
final class DungeonFootprints {
    private DungeonFootprints() {}

    private record Key(DungeonType type, boolean prepared, int x, int z) {}
    private static final Map<Key, Plan> ENTRIES = new ConcurrentHashMap<>();
    private static final Map<DungeonType, Plan> ARENAS = new ConcurrentHashMap<>();
    private static final Map<DungeonType, Plan> READY_ARENAS = new ConcurrentHashMap<>();
    private static final Map<Integer, List<ChunkPos>> EVENTS = new ConcurrentHashMap<>();
    private static final Map<Integer, Plan> SQUARES = new ConcurrentHashMap<>();

    /** The hot prefix covers actual work. Padding is a one-shot read-ahead, never renewed. */
    record Plan(List<ChunkPos> chunks, int hot, List<Integer> lastUse) {
        Plan {
            chunks = List.copyOf(chunks);
            lastUse = List.copyOf(lastUse);
            if (hot < 0 || hot > chunks.size() || hot != lastUse.size()) throw new IllegalArgumentException("Invalid terrain prefix");
        }

        Plan(List<ChunkPos> chunks, int hot) {
            this(chunks, hot, Collections.nCopies(hot, Integer.MAX_VALUE));
        }

        Plan move(int dx, int dz) {
            return dx == 0 && dz == 0 ? this : new Plan(translate(chunks, dx, dz), hot, lastUse);
        }
    }

    private static List<ChunkPos> translate(List<ChunkPos> offsets, int x, int z) {
        var chunks = new ArrayList<ChunkPos>(offsets.size());
        for (var p : offsets) chunks.add(new ChunkPos(x + p.x(), z + p.z()));
        return List.copyOf(chunks);
    }

    static Plan entry(DungeonType type, BlockPos origin, boolean prepared) {
        Key key = new Key(type, prepared, origin.getX() & 15, origin.getZ() & 15);
        return ENTRIES.computeIfAbsent(key, DungeonFootprints::build).move(origin.getX() >> 4, origin.getZ() >> 4);
    }

    static Plan generated(DungeonType type, BlockPos origin, boolean prepared) {
        if (!ArenaBlueprint.aligned(origin)) throw new IllegalArgumentException("Off-grid arena");
        var plans = prepared ? READY_ARENAS : ARENAS;
        return plans.computeIfAbsent(type, t -> arena(t, prepared)).move(origin.getX() >> 4, origin.getZ() >> 4);
    }

    private static Plan arena(DungeonType type, boolean prepared) {
        var fixed = ArenaBlueprint.of(type);
        var origin = new BlockPos(0, DungeonManager.SPAWN_PLATFORM_Y, 0);
        var uses = new LinkedHashMap<ChunkPos, Integer>();
        // Only the remaining server edits consume progress. Fixed-only chunks need one
        // successful load, not a renewal for the duration of the crop pass.
        if (!prepared && type == DungeonType.HERB_REALM) {
            cover(uses, HerbRealmDungeon.populateTerrain(origin, new Random(0)), 0);
        } else if (!prepared) {
            cover(uses, AncientCaveArenaLayout.activateSeals(AncientCaveArenaLayout.centerForSpawn(origin)), 0);
        }
        var terminal = new LinkedHashSet<ChunkPos>();
        box(terminal, origin, 1);
        if (type == DungeonType.HERB_REALM) {
            // Keep the path from the stairs to the keeper contiguous even on a cold reload.
            box(terminal, origin.offset(0, 0, 18), 2);
            box(terminal, HerbRealmDungeon.arenaFloorCenter(origin), 2);
        } else {
            // A dedicated cave triggers immediately. Include the entire usable shell, every
            // seal and spawn search, but not the air-only clear outside the walls.
            terminal.addAll(fixed.footprint());
            var center = AncientCaveArenaLayout.centerForSpawn(origin);
            box(terminal, center, 12);
            for (int dx : new int[]{-3, 3}) box(terminal, center.offset(dx, 0, 12), 5);
        }
        for (var p : terminal) uses.put(p, Integer.MAX_VALUE);
        var all = new LinkedHashSet<>(uses.keySet());
        if (!prepared) all.addAll(fixed.footprint());
        return new Plan(List.copyOf(all), uses.size(), List.copyOf(uses.values()));
    }

    static Plan buildUncached(DungeonType type, BlockPos origin, boolean prepared) {
        Key key = new Key(type, prepared, origin.getX() & 15, origin.getZ() & 15);
        return build(key).move(origin.getX() >> 4, origin.getZ() >> 4);
    }

    // The terrain generator builds each tower inside its own protochunks. Only actors need a hot prefix.
    static Plan withDragon(Plan plan, DragonArena arena) {
        var chunks = new LinkedHashSet<ChunkPos>();
        box(chunks, new BlockPos(arena.x(), 0, arena.z()), 2);
        for (var p : arena.spires()) box(chunks, p.crystal(), 1);
        var uses = new ArrayList<>(Collections.nCopies(chunks.size(), Integer.MAX_VALUE));
        for (int i = 0; i < plan.hot; i++)
            if (chunks.add(plan.chunks.get(i))) uses.add(plan.lastUse.get(i));
        chunks.addAll(plan.chunks());
        return new Plan(List.copyOf(chunks), uses.size(), uses);
    }

    private static Plan build(Key key) {
        BlockPos origin = new BlockPos(key.x, 0, key.z);
        var uses = new LinkedHashMap<ChunkPos, Integer>();
        int offset = 0;
        if (!key.prepared) offset = cover(uses, DungeonSpawnPlatformLayout.create(key.type, origin), 0);
        if (key.type == DungeonType.HERB_REALM) {
            // Seed changes the crop states, never the plot positions. Do not advance gameplay RNG.
            if (!key.prepared) cover(uses, HerbRealmDungeon.createPreparationEdits(origin, new Random(0)), offset);
        } else if (key.type == DungeonType.ANCIENT_CAVE) {
            // The dedicated event is immediately within the trigger radius, including its approach.
            cover(uses, AncientCaveArenaLayout.createPlacements(AncientCaveArenaLayout.centerForSpawn(origin)), offset);
        }
        var terminal = new LinkedHashSet<ChunkPos>();
        box(terminal, origin, 1);
        if (key.type == DungeonType.HERB_REALM) box(terminal, HerbRealmDungeon.arenaFloorCenter(origin), 2);
        for (var chunk : terminal) uses.put(chunk, Integer.MAX_VALUE);
        var hot = uses.keySet();
        var all = new LinkedHashSet<>(hot);
        // A ready nest needs the landing box plus withDragon's altar and spires, not the
        // seven optional chunks of a 3x3 entrance halo. Keep all mandatory checks hot.
        if (key.type != DungeonType.END) {
            for (int x = -1; x <= 1; x++)
                for (int z = -1; z <= 1; z++) all.add(new ChunkPos(x, z));
        }
        if (key.type == DungeonType.HERB_REALM && !key.prepared) {
            for (var p : hot) {
                for (int x = p.x() - 1; x <= p.x() + 1; x++)
                    for (int z = p.z() - 1; z <= p.z() + 1; z++) {
                        if (x >= (key.x - 64) >> 4 && x <= (key.x + 64) >> 4
                                && z >= (key.z - 16) >> 4 && z <= (key.z + 196) >> 4)
                            all.add(new ChunkPos(x, z));
                    }
            }
        }
        return new Plan(List.copyOf(all), hot.size(), List.copyOf(uses.values()));
    }

    private static int cover(Map<ChunkPos, Integer> chunks, List<? extends DungeonTemplate.Edit> edits, int offset) {
        return DungeonTemplate.visitChunks(edits, offset, (x, z, end) -> chunks.put(new ChunkPos(x, z), end));
    }

    private static void box(Set<ChunkPos> out, BlockPos pos, int radius) {
        for (int x = (pos.getX() - radius) >> 4; x <= (pos.getX() + radius) >> 4; x++)
            for (int z = (pos.getZ() - radius) >> 4; z <= (pos.getZ() + radius) >> 4; z++)
                out.add(new ChunkPos(x, z));
    }

    /** Every ordinary theme clears the full 27x27 prism. The shell clears 33x33.
     * Include the dedicated approach independently of the shell, including negative alignments. */
    static List<ChunkPos> encounter(int x, int z, boolean cave, boolean dedicated) {
        int id = (x & 15) | ((z & 15) << 4) | (cave ? 256 : 0) | (dedicated ? 512 : 0);
        var relative = EVENTS.computeIfAbsent(id, ignored -> {
            var center = new BlockPos(x & 15, 0, z & 15);
            var set = new LinkedHashSet<ChunkPos>();
            box(set, center, cave ? 16 : 13);
            // Last cave reinforcement at z=12 may search another five blocks for headroom.
            if (cave) {
                for (int dx : new int[]{-8, 8}) set.add(new ChunkPos((center.getX() + dx) >> 4, (center.getZ() + 17) >> 4));
                set.add(new ChunkPos(center.getX() >> 4, (center.getZ() + 17) >> 4));
            }
            if (dedicated) DungeonTemplate.visitChunks(AncientCaveArenaLayout.createPlacements(center), 0,
                    (cx, cz, end) -> set.add(new ChunkPos(cx, cz)));
            return List.copyOf(set);
        });
        return translate(relative, x >> 4, z >> 4);
    }

    /** Only probe the 5x5 support grid once the center actually passes the surface test. */
    static Plan outerSupport(int x, int z) {
        return square(x, z, 8);
    }

    private static Plan square(int x, int z, int r) {
        if (r > 8) return rectangle(x - r, z - r, x + r, z + r);
        int id = (x & 15) | ((z & 15) << 4) | (r << 8);
        return SQUARES.computeIfAbsent(id, key -> {
            int ox = key & 15, oz = (key >> 4) & 15;
            return rectangle(ox - r, oz - r, ox + r, oz + r);
        }).move(x >> 4, z >> 4);
    }

    static Plan rectangle(int minX, int minZ, int maxX, int maxZ) {
        var chunks = new ArrayList<ChunkPos>();
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++)
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) chunks.add(new ChunkPos(cx, cz));
        return new Plan(chunks, chunks.size());
    }
}
