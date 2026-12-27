package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.dungeon.DungeonTerrainLayout;
import com.yichede.yichederrpg.dungeon.DungeonTerrainStorage;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Real production allocator and filesystem cleaner, with disposable fixtures only; no live world. */
public final class DungeonTerrainRegressionTest {
    private static int assertions;
    private static void require(boolean value, String message) { assertions++; if (!value) throw new AssertionError(message); }
    private static void fails(IOAction action, String message) throws Exception {
        try { action.run(); throw new AssertionError(message); }
        catch (IOException expected) { assertions++; }
    }
    @FunctionalInterface private interface IOAction { void run() throws Exception; }

    public static void run() throws Exception {
        require(DungeonTerrainLayout.CENTER_SPACING == 4096, "center spacing = two radii + 2048 edge gap");
        for (int shift : new int[]{0, 320}) {
            int spacing = 4096 + shift * 2;
            var layout = new DungeonTerrainLayout(shift, shift != 0);
            Set<DungeonTerrainLayout.Center> issued = new HashSet<>();
            DungeonTerrainLayout.Center previous = null;
            for (int i = 0; i < 100_000; i++) {
                var p = layout.reserve();
                require(issued.add(p), "no duplicates including abandoned reservations");
                require(p.x() % spacing == 0 && p.z() % spacing == 0, "grid alignment");
                if (previous != null) {
                    long dx = Math.abs((long) p.x() - previous.x()), dz = Math.abs((long) p.z() - previous.z());
                    require(dx + dz == spacing, "consecutive reservations are adjacent, not randomly distant");
                    require(Math.max(dx, dz) - shift * 2 - 2048 >= 2048, "worst-case island offset keeps boundary gap");
                }
                // Every possible neighbour on the grid is separated by at least spacing.
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    var near = new DungeonTerrainLayout.Center(p.x() + dx * spacing, p.z() + dz * spacing);
                    if (issued.contains(near)) require(Math.max(Math.abs(p.x() - near.x()), Math.abs(p.z() - near.z()))
                            - shift * 2 - 2048 >= 2048, "nonconsecutive neighbours also maintain boundary gap");
                }
                previous = p;
            }
            require(layout.reservedCount() == 100_000 + (shift == 0 ? 0 : 1), "one-way high watermark");
        }
        var first = new DungeonTerrainLayout(0, false);
        first.reserve(); first.reserve(); // preparation cancelled; no release API exists
        require(!first.reserve().equals(new DungeonTerrainLayout.Center(0, 0)), "cancelled coordinates stay consumed");
        require(new DungeonTerrainLayout(0, false).reserve().equals(new DungeonTerrainLayout.Center(0, 0)), "independent dimension grid");
        for (long index : new long[]{1, 8, 9, 24, 25, 48, 49, 99_999, 100_000, 199_999_999}) {
            var p = DungeonTerrainLayout.at(index, 4096);
            require(p.x() % 4096 == 0 && p.z() % 4096 == 0, "ring boundary/large coordinate arithmetic");
        }
        try { DungeonTerrainLayout.at(-1, 4096); throw new AssertionError("negative slot accepted"); }
        catch (IllegalArgumentException expected) { assertions++; }
        var exhausted = new DungeonTerrainLayout(0, false);
        var cursor = DungeonTerrainLayout.class.getDeclaredField("next"); cursor.setAccessible(true);
        cursor.setLong(exhausted, 1_000_000_000L);
        try { exhausted.reserve(); throw new AssertionError("out-of-world slot accepted"); }
        catch (IllegalStateException expected) { require(exhausted.reservedCount() == 1_000_000_000L, "exhaustion never wraps cursor to old terrain"); }
        checkPreparationWindow();

        Path parent = Path.of("build/tmp/dungeon-terrain-tests").toAbsolutePath(); Files.createDirectories(parent);
        Path world = Files.createTempDirectory(parent, "world-");
        Path namespace = world.resolve("dimensions/yichederrpg"); Files.createDirectories(namespace);
        Path owned = namespace.resolve("dungeon_plains/region"); Files.createDirectories(owned);
        Files.writeString(owned.resolve("r.0.0.mca"), "disposable test terrain");
        Path other = namespace.resolve("hub/region"); Files.createDirectories(other);
        Files.writeString(other.resolve("keep.mca"), "unrelated fixture");
        Files.writeString(world.resolve("level.dat"), "keep world metadata");
        DungeonTerrainStorage.clean(world, "yichederrpg", "dungeon_plains");
        require(!Files.exists(owned.getParent()), "whole temporary dimension removed while stopped");
        require(Files.readString(other.resolve("keep.mca")).equals("unrelated fixture"), "other dimensions untouched");
        require(Files.exists(world.resolve("level.dat")), "world metadata untouched");
        DungeonTerrainStorage.clean(world, "yichederrpg", "dungeon_plains");
        require(!Files.exists(owned.getParent()), "cleanup idempotent after clean shutdown");
        Files.createDirectories(owned); Files.writeString(owned.resolve("crash.mca"), "abrupt stop remainder");
        DungeonTerrainStorage.clean(world, "yichederrpg", "dungeon_plains");
        require(!Files.exists(owned.getParent()), "startup cleanup handles crash leftovers");
        fails(() -> DungeonTerrainStorage.clean(world, "yichederrpg", "../hub"), "reject path escape");
        Files.writeString(namespace.resolve("dungeon_ice"), "not a directory");
        fails(() -> DungeonTerrainStorage.clean(world, "yichederrpg", "dungeon_ice"), "cleanup must report failure, not false success");
        require(Files.readString(namespace.resolve("dungeon_ice")).equals("not a directory"), "failure preserves obstruction");
        // Junction/symlink creation may require Windows developer mode. Report explicitly if unavailable.
        Path redirected = namespace.resolve("dungeon_desert");
        boolean junction = false;
        try { Files.createSymbolicLink(redirected, other); }
        catch (IOException | UnsupportedOperationException | SecurityException unavailable) {
            System.out.println("Dungeon terrain symlink fixture unavailable on this host: " + unavailable.getClass().getSimpleName());
            if (java.io.File.separatorChar == '\\') {
                createTestJunction(world, redirected, other);
                junction = true;
            }
        }
        if (Files.exists(redirected, LinkOption.NOFOLLOW_LINKS)) {
            fails(() -> DungeonTerrainStorage.clean(world, "yichederrpg", "dungeon_desert"), "redirected dimension refused");
            require(Files.exists(other.resolve("keep.mca")), "redirect target preserved");
            Files.delete(redirected); // remove only the fixture link, never its target
            Files.createDirectories(owned);
            Files.writeString(owned.resolve("keep-before-validation.mca"), "preflight must preserve this");
            Path nested = owned.resolve("redirect");
            if (junction) createTestJunction(world, nested, other);
            else Files.createSymbolicLink(nested, other);
            fails(() -> DungeonTerrainStorage.clean(world, "yichederrpg", "dungeon_plains"), "nested redirects refused before deletion");
            require(Files.exists(owned.resolve("keep-before-validation.mca")) && Files.exists(other.resolve("keep.mca")), "failed preflight preserves both trees");
            Files.delete(nested);
            if (junction) System.out.println("PASS: Windows junctions refused at dimension root and below region; target and siblings intact");
            DungeonTerrainStorage.clean(world, "yichederrpg", "dungeon_plains");
        }
        String root = "src/main/java/com/yichede/yichederrpg/dungeon/";
        String manager = Files.readString(Path.of(root + "DungeonManager.java"));
        require(!manager.contains("CONSUMED_ENTRY_CENTERS") && !manager.contains("RANDOM.nextInt(2001)"), "all paths share monotonic allocation");
        require(manager.contains("reserveTerrain(level, true)") && manager.contains("new BlockPos(baseX, SPAWN_PLATFORM_Y, baseZ)"), "outer fallback stays in burned slot");
        require(manager.contains("int inFlight = ACTIVE_PRELOADS.size() + BudgetedTerrainWork.inFlight()")
                && manager.contains("!work.requestPreparationChunk(inFlight, ENTRY_PRELOAD_CONCURRENCY)"), "round-robin jobs share a global outstanding preload cap");
        require(manager.contains("level.getWorldBorder().isWithinBounds"), "configured world border checked before generation");
        String destroy = manager.substring(manager.indexOf("private static void executeDestroy"));
        require(!destroy.contains("delete") && !destroy.contains("setBlock") && !destroy.contains("level.close"), "no runtime terrain deletion or dimension close");
        require(manager.contains("if (dungeonLevel == null || !terrainAvailable(levelKey))"), "admission fails closed after cleanup failure");
        String pool = manager.substring(manager.indexOf("private static PoolPreparationTarget findPoolTargetNeedingSlot"),
                manager.indexOf("private interface DungeonPrepTask"));
        require(pool.contains("ServerLevel level = server.getLevel(levelKey)")
                && pool.contains("if (level == null || !terrainAvailable(levelKey)) continue;")
                && pool.contains("!capacity(level).prefetch()"), "pool requires loaded, clean, available terrain");
        require(manager.contains("rotatePreparationWindow(job)") && manager.contains("ENTRY_PREPARATION_WINDOW = 4")
                && manager.contains("pending.expired(server, sessions, now, timeout)"), "fair bounded preparation and cancelled queue cleanup");
        require(manager.contains("!DungeonCapacity.prefetch()") && manager.contains("tasks.clear()")
                && manager.contains("DEMAND.clear()"), "background capacity and cleanup guards");
        require(Files.readString(Path.of(root + "DungeonEventHandler.java")).contains("if (playersInInstance(sl, info).isEmpty()) continue;"), "rift countdown pauses without occupants");
        require(Files.readString(Path.of(root + "DungeonSessionEvents.java")).contains("registerGuardian(level, mob)"), "guardian registration restored on chunk reload");
        System.out.println("Dungeon terrain regression assertions: " + assertions);
    }

    // A directory junction, unlike a Windows symbolic link, does not need developer mode.
    // Only create links inside the fresh synthetic test world. Never run a shell deletion.
    private static void createTestJunction(Path world, Path link, Path target) throws Exception {
        var root = world.toRealPath();
        require(link.getParent().toRealPath().startsWith(root) && target.toRealPath().startsWith(root)
                && !Files.exists(link, LinkOption.NOFOLLOW_LINKS), "junction scoped to fresh fixture");
        var command = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command",
                "New-Item -ItemType Junction -Path $env:RPG_TEST_LINK -Target $env:RPG_TEST_TARGET -ErrorAction Stop | Out-Null");
        command.environment().put("RPG_TEST_LINK", link.toString());
        command.environment().put("RPG_TEST_TARGET", target.toString());
        var p = command.inheritIO().start();
        if (!p.waitFor(15, java.util.concurrent.TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new AssertionError("junction fixture timed out");
        }
        require(p.exitValue() == 0 && Files.isSameFile(link, target), "create temporary junction");
    }

    @SuppressWarnings("unchecked")
    private static void checkPreparationWindow() throws Exception {
        Class<?> manager = com.yichede.yichederrpg.dungeon.DungeonManager.class;
        Class<?> jobClass = Class.forName(manager.getName() + "$DungeonPreparationJob");
        var constructor = jobClass.getDeclaredConstructor(UUID.class,
                com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType.class, net.minecraft.resources.ResourceKey.class,
                UUID.class, List.class, int.class, net.minecraft.world.item.Item.class,
                Class.forName(manager.getName() + "$PreparedDungeonSlot"));
        constructor.setAccessible(true);
        List<Object> jobs = new ArrayList<>();
        for (int i = 0; i < 10; i++) jobs.add(constructor.newInstance(UUID.randomUUID(),
                com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType.PLAINS, null, UUID.randomUUID(), List.of(),
                20, net.minecraft.world.item.Items.AIR, null));
        var field = manager.getDeclaredField("PENDING_ENTRIES"); field.setAccessible(true);
        Deque<Object> queue = (Deque<Object>) field.get(null);
        List<Object> saved = new ArrayList<>(queue);
        var rotate = manager.getDeclaredMethod("rotatePreparationWindow", jobClass); rotate.setAccessible(true);
        try {
            queue.clear(); queue.addAll(jobs);
            for (int turn = 0; turn < 40; turn++) {
                Object current = queue.removeFirst();
                require(current == jobs.get(turn % 4), "only four active jobs rotate fairly");
                rotate.invoke(null, current);
            }
            require(new ArrayList<>(queue).equals(jobs), "waiting entries retain FIFO order");
            queue.removeFirst(); // completed first job admits the previously fifth job
            for (int turn = 0; turn < 4; turn++) {
                Object current = queue.removeFirst();
                require(current == jobs.get(turn + 1), "completion admits exactly one queued job");
                rotate.invoke(null, current);
            }
            queue.clear(); queue.add(jobs.getFirst());
            Object only = queue.removeFirst(); rotate.invoke(null, only);
            require(queue.size() == 1 && queue.peekFirst() == only, "single-job scheduling stable");
        } finally { queue.clear(); queue.addAll(saved); }
    }
}
