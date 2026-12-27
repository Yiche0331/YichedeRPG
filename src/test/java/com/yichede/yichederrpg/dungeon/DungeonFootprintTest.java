package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.world.level.ChunkPos;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Exercise the same cached masks and server-thread preloader used by both kinds of jobs. */
public final class DungeonFootprintTest {
    private DungeonFootprintTest() {}
    static void require(boolean b, String why) { if (!b) throw new AssertionError(why); }

    public static void run() {
        int count = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            var pos = new BlockPos(x - 4096, 80, z + 4096);
            for (var type : DungeonType.values()) {
                checkEntry(type, pos);
                count++;
            }
            checkEncounters(pos);
        }
        checkLastUse();
        checkWindow();
        checkRecovery();
        checkSuspension();
        checkVanillaTicket();
        System.out.println("PASS: " + count + " dungeon alignments; fresh, prepared, translated, encounter and End masks; reload windows");
    }

    private static void checkEntry(DungeonType type, BlockPos pos) {
        var plan = DungeonFootprints.entry(type, pos, false);
        var existing = DungeonFootprints.entry(type, pos, true);
        require(plan.equals(DungeonFootprints.entry(type, pos.offset(4096, 123, -8192), false).move(-256, 512)),
                "cache retains no absolute chunk");
        var hot = prefix(plan);
        var warm = prefix(existing);
        for (var p : DungeonSpawnPlatformLayout.create(type, pos)) require(hot.contains(ChunkPos.pack(p.pos())), "platform");
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            long key = ChunkPos.pack(pos.offset(dx, 0, dz));
            require(hot.contains(key) && warm.contains(key), "teleport ready box");
        }
        if (type == DungeonType.END_OUTER) {
            var support = DungeonFootprints.outerSupport(pos.getX(), pos.getZ());
            var grid = new HashSet<Long>();
            for (int x = -8; x <= 8; x += 4) for (int z = -8; z <= 8; z += 4)
                grid.add(ChunkPos.pack(pos.offset(x, 0, z)));
            require(grid.size() == 4 && grid.equals(prefix(support)), "outer support grid");
        } else if (type == DungeonType.END) {
            var center = DragonArena.center(pos);
            var arena = DragonArena.at(198, center.getX(), center.getZ());
            require(existing.hot() == existing.chunks().size(), "ready nest has no entrance padding");
            for (var base : List.of(plan, existing)) {
                var dragon = DungeonFootprints.withDragon(base, arena);
                var chunks = prefix(dragon);
                require(chunks.containsAll(prefix(base)) && chunks.contains(ChunkPos.pack(center))
                        && !chunks.contains(ChunkPos.pack(0, 0)), "local activation, not world origin");
                for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++)
                    require(chunks.contains(ChunkPos.pack(center.offset(x,0,z))), "altar activation box");
                for (var spire : arena.spires())
                    for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                        require(chunks.contains(ChunkPos.pack(spire.crystal().offset(x,0,z))), "local crystal");
                require(dragon.equals(DungeonFootprints.withDragon(dragon, arena)), "deduplicated activation");
            }
        } else if (type == DungeonType.HERB_REALM) {
            var edits = HerbRealmDungeon.createPreparationEdits(pos, new Random(pos.asLong()));
            // Independent walk of all ordered edits, including randomized plots and overlapping parts.
            for (var edit : edits) require(hot.contains(ChunkPos.pack(edit.pos())), "herb outside warm prefix");
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                long key = ChunkPos.pack(HerbRealmDungeon.arenaFloorCenter(pos).offset(dx, 0, dz));
                require(hot.contains(key) && warm.contains(key), "gatekeeper ready box");
            }
            if ((pos.getX() & 15) == 0 && (pos.getZ() & 15) == 0)
                require(plan.hot() == 30 && plan.chunks().size() == 66, "aligned herb reference mask");
        } else if (type == DungeonType.ANCIENT_CAVE) {
            for (var edit : AncientCaveArenaLayout.createPlacements(AncientCaveArenaLayout.centerForSpawn(pos))) {
                long key = ChunkPos.pack(edit.pos());
                require(hot.contains(key) && warm.contains(key), "cave approach or seal");
            }
        }
    }

    private static Set<Long> prefix(DungeonFootprints.Plan plan) {
        Set<Long> keys = new HashSet<>();
        for (var p : plan.chunks()) require(keys.add(p.pack()), "duplicate load");
        require(plan.hot() > 0 && plan.hot() <= 42, "bounded hot window");
        keys.clear();
        for (int i = 0; i < plan.hot(); i++) keys.add(plan.chunks().get(i).pack());
        return keys;
    }

    private static void checkEncounters(BlockPos center) {
        var regular = DungeonFootprints.encounter(center.getX(), center.getZ(), false, false);
        require(new HashSet<>(regular).equals(new HashSet<>(BudgetedTerrainWork.chunks(center.getX(), center.getZ(),13))),
                "ordinary 27x27 clearing preserved");
        for (boolean dedicated : new boolean[]{false, true}) {
            var mask = DungeonFootprints.encounter(center.getX(), center.getZ(), true, dedicated);
            Set<Long> keys = new HashSet<>();
            for (var cp : mask) require(keys.add(cp.pack()),"duplicate cave request");
            var edits = dedicated ? AncientCaveArenaLayout.createPlacements(center) : DungeonEncounterLayouts.caveShell(center);
            for (var edit : edits) require(keys.contains(ChunkPos.pack(edit.pos())), "cave edit");
            for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 17; dz++)
                require(keys.contains(ChunkPos.pack(center.offset(dx,0,dz))), "standing search");
        }
    }

    private static void checkLastUse() {
        for (var type : DungeonType.values()) {
            var pos = type == DungeonType.END ? new BlockPos(118, 49, 0) : new BlockPos(-4096, 80, 4096);
            var plan = DungeonFootprints.entry(type, pos, false);
            var expected = new HashMap<Long,Integer>();
            int end = 0;
            for (var edit : DungeonSpawnPlatformLayout.create(type, pos))
                expected.put(ChunkPos.pack(edit.pos()), ++end);
            if (type == DungeonType.HERB_REALM) {
                for (var edit : HerbRealmDungeon.createPreparationEdits(pos, new Random(196)))
                    expected.put(ChunkPos.pack(edit.pos()), ++end);
                var center = HerbRealmDungeon.arenaFloorCenter(pos);
                for (var cp : BudgetedTerrainWork.chunks(center.getX(), center.getZ(), 2))
                    expected.put(cp.pack(), Integer.MAX_VALUE);
            } else if (type == DungeonType.ANCIENT_CAVE) {
                for (var edit : AncientCaveArenaLayout.createPlacements(AncientCaveArenaLayout.centerForSpawn(pos)))
                    expected.put(ChunkPos.pack(edit.pos()), ++end);
            }
            for (var cp : BudgetedTerrainWork.chunks(pos.getX(), pos.getZ(), 1))
                expected.put(cp.pack(), Integer.MAX_VALUE);
            require(expected.size() == plan.hot(), "no padding classified as construction");
            for (int i = 0; i < plan.hot(); i++)
                require(plan.lastUse().get(i).equals(expected.get(plan.chunks().get(i).pack())), "final use " + type);
        }
    }

    private static final class Gate implements TerrainWindow.Access {
        final List<CompletableFuture<Object>> requests = new ArrayList<>();
        final List<ChunkPos> positions = new ArrayList<>();
        final Set<ChunkPos> kept = new HashSet<>();
        boolean enabled, loaded, immediate, failNow;
        int renewals;
        @Override public CompletableFuture<?> request(ChunkPos p) {
            if (!enabled) return null;
            var future = new CompletableFuture<>();
            positions.add(p);
            requests.add(future);
            if (failNow) future.complete(ChunkResult.error("synchronous failure"));
            else if (immediate) future.complete(null);
            return future;
        }
        @Override public boolean loaded(ChunkPos p) { return loaded; }
        @Override public void renew(ChunkPos p) { kept.add(p); renewals++; }
    }

    private static void checkRecovery() {
        var done = new ChunkPos(-1, 0);
        var landing = new ChunkPos(0, 0);
        var padding = new ChunkPos(1, 0);
        var plan = new DungeonFootprints.Plan(List.of(done, landing, padding), 2, List.of(10, Integer.MAX_VALUE));
        var window = new TerrainWindow(plan);
        var world = new Gate();
        world.enabled = true;
        require(!window.advance(world, 1, 2), "initial two requests");
        require(!window.advance(world, 70, 2) && world.requests.size() == 2, "no duplicate after a long stall");
        world.requests.forEach(f -> f.complete(null));
        world.loaded = true;
        require(!window.advance(world, 71, 2) && world.requests.size() == 3, "finish read-ahead");
        world.requests.getLast().complete(null);
        require(window.advance(world, 72, 2), "preload complete");
        window.advanced(10);
        world.kept.clear();
        require(window.readyAfterPause(world, 140, 2) && world.kept.equals(Set.of(landing)), "only landing renewed");
        require(window.readyAfterPause(world, 161, 2), "same renewal interval");
        require(window.readyAfterPause(world, 171, 2), "31 ticks of the ticket used before pause");
        world.loaded = false;
        require(!window.readyAfterPause(world, 201, 2), "30 tick pause exhausted an older ticket");
        require(!window.readyAfterPause(world, 300, 2), "wait for recovery without copying the request");
        require(world.positions.equals(List.of(done, landing, padding, landing)), "no replay of retired or padding chunks");
        world.requests.getLast().complete(null);
        world.loaded = true;
        require(window.readyAfterPause(world, 301, 2), "resume construction");

        // More than six chunks, with the pool interrupted on every turn. Rewinding on every
        // pause would keep checking the first six hot chunks and starve the rest forever.
        Gate busy = new Gate();
        busy.enabled = busy.immediate = true;
        var chunks = BudgetedTerrainWork.chunks(0, 0, 28);
        var queued = new TerrainWindow(new DungeonFootprints.Plan(chunks, chunks.size()));
        int tick = 0;
        while (!queued.advance(busy, ++tick, 2)) require(tick <= 20, "pool preload bounded");
        boolean recovered = false;
        for (int attempt = 0; attempt < 16 && !recovered; attempt++) {
            tick += attempt == 0 ? 70 : 6;
            recovered = queued.readyAfterPause(busy, tick, 2);
        }
        require(recovered && busy.positions.size() == chunks.size() * 2, "interrupted pool recovery progresses");
        require(busy.positions.subList(chunks.size(), busy.positions.size()).equals(chunks), "recover in order, once");
    }

    private static void checkSuspension() {
        var finished = new ChunkPos(0, 0);
        var needed = new ChunkPos(1, 0);
        var next = new ChunkPos(2, 0);
        var window = new TerrainWindow(new DungeonFootprints.Plan(List.of(finished, needed, next), 3,
                List.of(1, Integer.MAX_VALUE, Integer.MAX_VALUE)));
        var world = new Gate();
        world.enabled = true;
        require(!window.advance(world, 0, 2), "first background slice");
        window.suspend();
        require(world.requests.stream().noneMatch(CompletableFuture::isCancelled), "leave shared requests alone");
        world.requests.forEach(f -> f.complete(null));
        world.loaded = true;
        require(!window.advance(world, 1, 2) && world.positions.equals(List.of(finished, needed, next)),
                "immediate resume uses resident prefix");
        world.requests.getLast().complete(null);
        require(window.advance(world, 2, 2), "finish warm resume");
        window.advanced(1);
        window.suspend();
        world.loaded = false;
        require(!window.readyAfterPause(world, 200, 2) && world.positions.equals(List.of(finished, needed, next, needed, next)),
                "reload only unconsumed positions once after ticket expiry");
        world.requests.forEach(f -> f.complete(null));
        require(window.readyAfterPause(world, 201, 2), "resume within concurrency cap");
    }

    private static void checkVanillaTicket() {
        var storage = new net.minecraft.world.level.TicketStorage();
        var type = new net.minecraft.server.level.TicketType(com.yichede.yichederrpg.registry.ModTerrainTickets.PRELOAD_TICKS, net.minecraft.server.level.TicketType.FLAG_LOADING);
        var chunk = new ChunkPos(-1, 8);
        storage.addTicketWithRadius(type, chunk, 0);
        var ticket = storage.getTickets(chunk.pack()).getFirst();
        for (int cycle = 0; cycle < 10; cycle++) {
            for (int tick = 0; tick < 56; tick++) ticket.decreaseTicksLeft();
            require(!ticket.isTimedOut(), "active ticket");
            storage.addTicketWithRadius(type, chunk, 0);
            require(storage.getTickets(chunk.pack()).size() == 1 && storage.getTickets(chunk.pack()).getFirst() == ticket,
                    "renewal does not stack loads");
        }
        for (int i = 0; i <= 60; i++) ticket.decreaseTicksLeft();
        require(ticket.isTimedOut(), "short ticket expires after renewals stop");
    }

    private static void checkWindow() {
        var plan = DungeonFootprints.entry(DungeonType.HERB_REALM, BlockPos.ZERO, false);
        for (int cap : new int[]{2,4}) {
            Gate world = new Gate();
            var window = new TerrainWindow(plan);
            require(!window.advance(world, 0, cap) && world.requests.isEmpty(), "deferred request");
            world.enabled = true;
            require(!window.advance(world, 1, cap) && world.requests.size() == cap, "cap");
            require(!window.advance(world, 2, cap) && world.requests.size() == cap, "pending futures");
            world.requests.getLast().complete(null);
            require(!window.advance(world, 3, cap) && world.requests.size() == cap + 1, "out of order");
            boolean complete = false;
            for (int tick = 4; tick < 100 && !complete; tick++) {
                world.requests.forEach(f -> f.complete(null));
                complete = window.advance(world, tick, cap);
            }
            require(complete && world.requests.size() == plan.chunks().size(), "each chunk exactly once");
            window.maintain(world, 900);
            require(world.kept.isEmpty(), "no implicit load after pause");
            world.loaded = true;
            for (int now = 928; now <= 1000; now += 4) {
                world.renewals = 0;
                window.maintain(world, now);
                require(world.renewals <= TerrainWindow.MAX_RENEWALS, "bounded renewals");
            }
            require(world.kept.equals(new HashSet<>(plan.chunks().subList(0,plan.hot()))), "only work prefix retained");
        }
        var warm = new Gate();
        warm.enabled = warm.loaded = warm.immediate = true;
        var survey = DungeonFootprints.outerSupport(0, 0);
        require(new TerrainWindow(survey).advance(warm, 10, 4) && warm.requests.size() == 4, "no warm survey delay");
        var pool = new TerrainWindow(survey);
        require(!pool.advance(warm, 11, 2) && warm.requests.size() == 6, "synchronous requests also consume capacity");
        require(pool.advance(warm, 12, 2) && warm.requests.size() == 8, "second warm pool turn");
        warm.failNow = true;
        try {
            new TerrainWindow(survey).advance(warm, 11, 4);
            throw new AssertionError("synchronous error ignored");
        } catch (IllegalStateException expected) {
            require(warm.requests.size() == 9, "synchronous error stops new requests");
        }
        for (int mode = 0; mode < 3; mode++) {
            var world = new Gate();
            world.enabled = true;
            var window = new TerrainWindow(plan);
            window.advance(world, 0, 4);
            var future = world.requests.getFirst();
            if (mode == 0) future.cancel(false);
            if (mode == 1) future.complete(ChunkResult.error("test unavailable"));
            if (mode == 2) future.completeExceptionally(new IllegalStateException("fixture"));
            try {
                window.advance(world, 1, 4);
                throw new AssertionError("failed request continued");
            } catch (IllegalStateException expected) {
                require(!world.requests.getLast().isDone(), "shared loads are not cancelled");
            }
        }
    }
}
