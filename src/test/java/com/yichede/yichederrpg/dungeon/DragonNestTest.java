package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.registry.ModTerrainTickets;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.*;
import static net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.*;

/** Uses the production grid, terrain codec, chunk filling, height queries and navigation without opening a save. */
final class DragonNestTest {
    private static int assertions;
    private static void check(boolean ok, String msg) {
        assertions++;
        if (!ok) throw new AssertionError(msg);
    }

    private static void twoParties() {
        var data = new DungeonSessionData();
        var scopes = new RewardReceiptScopes();
        UUID idA = scopes.allocate(), idB = scopes.allocate();
        UUID playerA = UUID.randomUUID(), playerB = UUID.randomUUID();
        UUID bossA = UUID.randomUUID(), bossB = UUID.randomUUID();
        data.create(idA, playerA, List.of(playerA), "end", 120, "normal");
        data.create(idB, playerB, List.of(playerB), "end", 240, "normal");
        for (var id : List.of(idA,idB)) {
            var session = data.session(id);
            DungeonSessionData.transition(session, DungeonLifecycle.READY);
            DungeonSessionData.transition(session, DungeonLifecycle.ENTERING);
            DungeonSessionData.transition(session, DungeonLifecycle.RUNNING);
        }
        var a = new DragonBattle(idA, bossA, DragonArena.at(198, -4096, 0));
        var b = new DragonBattle(idB, bossB, DragonArena.at(198, -8192, 0));
        check(a.barId().equals(idA) && b.barId().equals(idB), "independent boss bars");
        check(a.ownsBoss(idA, bossA) && !a.ownsBoss(idB, bossA) && !a.ownsBoss(idA, bossB), "double identity");
        for (int i = 0; i < 10; i++) {
            check(a.registerCrystal(new UUID(1,i)) && b.registerCrystal(new UUID(2,i)), "initial crystals");
        }
        check(!a.breakCrystal(new UUID(2,0)) && a.breakCrystal(new UUID(1,0))
                && !a.breakCrystal(new UUID(1,0)), "foreign/duplicate notification");
        check(a.liveCrystals() == 9 && b.liveCrystals() == 10, "isolated healing sources");
        check(a.summary("A").startsWith("#1 ") && b.summary("B").startsWith("#2 "), "distinct receipt-scope display IDs");
        check(a.summary("A").contains("X -4096 Z 0｜A｜水晶 9/10")
                && b.summary("B").contains("X -8192 Z 0｜B｜水晶 10/10"), "monitor reads each local fight");
        var phaseA = new DragonPhaseInstance[EnderDragonPhase.getCount()];
        var phaseB = new DragonPhaseInstance[EnderDragonPhase.getCount()];
        // These constructors and accessors do not touch the entity. No fabricated server world.
        new DragonFlight(a,null).fill(phaseA);
        new DragonFlight(b,null).fill(phaseB);
        for (var key : List.of(HOLDING_PATTERN,LANDING_APPROACH,LANDING,TAKEOFF,STRAFE_PLAYER,
                SITTING_SCANNING,CHARGING_PLAYER,DYING)) {
            int i = key.getId();
            check(phaseA[i] != phaseB[i] && phaseA[i].getPhase() == key && phaseB[i].getPhase() == key,
                    "per-entity phase " + i);
        }
        for (var key : List.of(LANDING,DYING)) {
            check(phaseA[key.getId()].getFlyTargetLocation().equals(a.navigation.altar)
                    && phaseB[key.getId()].getFlyTargetLocation().equals(b.navigation.altar), "local landing and death");
        }
        phaseA[LANDING_APPROACH.getId()].begin();
        phaseA[LANDING_APPROACH.getId()].doServerTick(null); // empty roster
        check(a.navigation.inside(phaseA[LANDING_APPROACH.getId()].getFlyTargetLocation()), "no target falls back locally");
        check(phaseB[LANDING_APPROACH.getId()].getFlyTargetLocation() == null, "no shared phase state");
        check(!a.finish(idB,bossA) && !b.finish(idB,bossA), "no cross-session victory");
        check(DungeonSessions.beginExtraction(data.session(idA), "end", 0, 1000) && a.finish(idA,bossA)
                && !a.finish(idA,bossA) && !a.breakCrystal(new UUID(1,1)), "one victory");
        data.close(idA);
        check(data.instance(playerA) == null && data.instance(playerB).equals(idB) && !b.defeated()
                && b.liveCrystals() == 10 && "RUNNING".equals(data.session(idB).getStringOr("state","")),
                "one close does not disturb another run");
    }

    private static void commands() {
        var dispatcher = new com.mojang.brigadier.CommandDispatcher<CommandSourceStack>();
        com.yichede.yichederrpg.command.RPGCommands.onRegisterCommands(
                new net.neoforged.neoforge.event.RegisterCommandsEvent(dispatcher, Commands.CommandSelection.DEDICATED, null));
        var console = new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, net.minecraft.world.phys.Vec2.ZERO,
                null, PermissionSet.ALL_PERMISSIONS, Component.literal("test"), null);
        var normal = console.withPermission(PermissionSet.NO_PERMISSIONS);
        for (String command : List.of("rpg dungeon status", "rpg dungeon status end", "rpg dungeon status end 2")) {
            var parsed = dispatcher.parse(command,console);
            check(!parsed.getReader().canRead() && parsed.getContext().getCommand() != null, "console parses " + command);
            check(dispatcher.parse(command,normal).getReader().canRead(), "ordinary player denied " + command);
        }
        check(dispatcher.parse("rpg dungeon status end 0",console).getReader().canRead(), "page minimum");
    }

    private static void flightWindow() {
        var storage = new net.minecraft.world.level.TicketStorage();
        var ticket = ModTerrainTickets.newFlightTicket();
        check(ticket.doesLoad() && ticket.doesSimulate() && !ticket.persist()
                && !ticket.shouldKeepDimensionActive() && ticket.hasTimeout(), "transient simulation only");
        var initial = new ChunkPos(-256,0);
        var next = new ChunkPos(-255,0);
        int radius = ModTerrainTickets.FLIGHT_RADIUS;
        storage.addTicketWithRadius(ticket,initial,radius);
        var first = storage.getTickets(initial.pack()).getFirst();
        check(ChunkLevel.isEntityTicking(first.getTicketLevel()+1)
                && !ChunkLevel.isEntityTicking(first.getTicketLevel()+2), "small ticking neighborhood");
        for (int i = 0; i < 21; i++) first.decreaseTicksLeft();
        storage.addTicketWithRadius(ticket,initial,radius);
        check(storage.getTickets(initial.pack()).size() == 1, "renewal is idempotent");
        storage.addTicketWithRadius(ticket,next,radius);
        storage.removeTicketWithRadius(ticket,initial,radius);
        check(storage.getTickets(initial.pack()).isEmpty() && storage.getTickets(next.pack()).size() == 1,
                "slide without leaving an active trail");
        var last = storage.getTickets(next.pack()).getFirst();
        for (int i=0; i<=60; i++) last.decreaseTicksLeft();
        check(last.isTimedOut(), "no immortal flight tickets");
    }

    static void verify(DungeonWorldFixture f) throws Exception {
        allocation();
        thresholds();
        twoParties();
        commands();
        flightWindow();
        // This headless world fixture has no item data pack. Bind just the two stacks used here.
        var defaults = net.minecraft.core.component.DataComponentMap.builder()
                .set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64).build();
        net.minecraft.core.registries.BuiltInRegistries.ITEM.listElements()
                .filter(h -> h.value() == Items.END_CRYSTAL || h.value() == Items.OBSIDIAN)
                .filter(h -> !h.areComponentsBound()).forEach(h -> h.bindComponents(defaults));
        ItemStack held = new ItemStack(Items.END_CRYSTAL, 3);
        check(DungeonSessionEvents.nestCrystal(ModDimensions.DUNGEON_END_LEVEL, held)
                && held.getCount() == 3, "stop extra crystals before vanilla consumes the stack");
        check(!DungeonSessionEvents.nestCrystal(Level.END, held)
                && !DungeonSessionEvents.nestCrystal(ModDimensions.DUNGEON_END_OUTER_LEVEL, held)
                && !DungeonSessionEvents.nestCrystal(ModDimensions.DUNGEON_END_LEVEL, new ItemStack(Items.OBSIDIAN)),
                "preserve End, outer island and unrelated item interactions");
        var dimensionType = DungeonWorldFixture.DIMENSIONS.resolveSibling("dimension_type").resolve("dungeon_end.json");
        var json = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(dimensionType)).getAsJsonObject();
        check(!json.get("has_ender_dragon_fight").getAsBoolean(), "one manager per session, not per level");
        check(f.json("end").get("theme").getAsString().equals("end"), "dragon generator");
        var generator = (DungeonChunkGenerator) f.decode(f.json("end"));
        var state = f.state(generator, DungeonWorldFixture.SEED);
        var shapes = EnumSet.noneOf(DragonArena.Shape.class);
        var unique = new HashSet<Long>();
        int last = 7079 * CENTER_SPACING;
        for (int i = 0; i < 256 && shapes.size() < DragonArena.Shape.values().length; i++) {
            var slot = at(i, CENTER_SPACING);
            int x = i == 0 ? -last : i == 1 ? last : slot.x();
            int z = i == 0 ? last : i == 1 ? -last : slot.z();
            var arena = DragonArena.at(state.seed(), x, z);
            check(arena.equals(DragonArena.at(state.seed(), x, z)), "deterministic for chunk reload");
            check(!arena.equals(DragonArena.at(state.seed()+1, x, z)), "world seed");
            check(unique.add(arena.seed()), "no repeated slot seed");
            var center = new BlockPos(x, 0, z);
            check(DragonArena.center(DragonArena.entry(center)).equals(center), "entry distinct from altar");
            navigation(arena);
            if (!shapes.add(arena.shape()) && i > 1) continue;
            check(arena.spires().size() == 10 && arena.spires().stream().filter(DragonArena.Spire::cage).count() == 2,
                    "ten towers with two cages");
            var towers = new HashSet<BlockPos>();
            for (var spire : arena.spires()) {
                var c = spire.crystal();
                var chunk = f.build(new ChunkPos(c.getX() >> 4, c.getZ() >> 4), generator, state);
                check(towers.add(c) && chunk.getBlockState(c.below()).is(Blocks.BEDROCK)
                        && chunk.getBlockState(c.below(2)).is(Blocks.OBSIDIAN), "crystal anchor");
                check(chunk.getBlockState(c).isAir() && chunk.getBlockState(c.above()).isAir(), "crystal clearance");
                check(chunk.getBlockState(c.above(3)).is(Blocks.IRON_BARS) == spire.cage(), "guarded crystal");
            }
            int previous = DragonArena.FLOOR;
            for (int step = 0; step <= 128; step += 16) {
                var pos = new ChunkPos((x + step) >> 4, z >> 4);
                var chunk = f.build(pos, generator, state);
                generator.applyBiomeDecoration(null,chunk,null);
                for (int col = 0; col < 256; col++) {
                    int dx = step + (col & 15), dz = col >> 4;
                    int h = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x + dx, z + dz);
                    var column = generator.getBaseColumn(x + dx, z + dz, f.height, state);
                    check(h == column.topBlockY(), "chunk vs height query");
                    if (dz == 0 && dx > 0 && dx <= 124) {
                        check(Math.abs(previous - h) <= 1, "walkable approach");
                        if (dx == DRAGON_LANDING_X) check(h == DragonArena.ENTRY_Y-1, "platform floor");
                        previous = h;
                    }
                }
            }
            var empty = new ChunkPos((x+176) >> 4,z >> 4);
            check(f.build(empty,generator,state).getHighestFilledSectionIndex() == -1, "empty outside island");
        }
        check(shapes.size() == 5, "all variants covered");
        System.out.println("PASS: local dragon arenas, navigation, one-way reservations and capacity: " + assertions + " checks");
    }

    private static void navigation(DragonArena arena) {
        var nav = new DragonNavigation(arena);
        var seen = new HashSet<Vec3>();
        for (int i = 0; i < DragonNavigation.COUNT; i++) {
            var n = nav.node(i);
            check(seen.add(n) && nav.inside(n) && nav.closest(n,0,24) == i, "24 distinct reachable targets");
            for (var p : arena.spires()) {
                double dx = n.x - p.x() - .5, dz = n.z - p.z() - .5;
                check(Math.hypot(dx, dz) > p.radius()+7 || n.y >= p.top()+12, "tower clearance");
            }
            if (i < 20) {
                int next = nav.next(i, true, i < 12);
                check(nav.next(next, false, i < 12) == i, "bidirectional flight ring");
            }
        }
        check(!nav.inside(nav.altar.add(137,0,0)) && !nav.inside(nav.altar.add(0,200,0)), "combat leash");
        check(nav.approach(nav.altar.add(80,0,0)).x == nav.altar.x-40, "approach opposite player");
        check(nav.inside(nav.opposite(0,0)) && nav.inside(nav.inner(nav.altar))
                && nav.inside(nav.returnPoint(nav.altar.add(900,0,0))), "fallback inside local arena");
        if (arena.x() != 0 || arena.z() != 0) check(!nav.inside(new Vec3(.5,64,.5)), "world origin forbidden");
    }

    private static void allocation() {
        var d = new DungeonTerrainLayout(0, false);
        var all = d.grid(-30e6,-30e6,30e6,30e6);
        check(d.capacity(all).remaining() == 200477281L, "safe dragon grid");
        var outer = new DungeonTerrainLayout(OUTER_SEARCH, true);
        check(outer.capacity(outer.grid(-30e6,-30e6,30e6,30e6)).total() == 149989008L, "outer offset");
        check(d.capacity(d.grid(-1024,-1024,1024,1024)).exhausted(), "exclusive upper border");
        int last = 7079 * CENTER_SPACING;
        var far = d.grid(last-1024,-last-1024,last+1025,-last+1025);
        check(d.reserve(far).equals(new Center(last,-last)), "far shifted border");
        check(d.capacity(far).exhausted() && d.capacity(all).remaining() == 0, "last point does not wrap");
        var rand = new Random(198);
        for (int i = 0; i < 350; i++) {
            int x0 = rand.nextInt(21)-10, z0 = rand.nextInt(21)-10;
            var g = new Grid(x0,z0,x0+rand.nextInt(9),z0+rand.nextInt(9));
            var actual = new DungeonTerrainLayout(0, false);
            int n = 0;
            for (long index = 0; index < g.limit(); index++) {
                check(g.before(index) == n, "spiral prefix count");
                var p = at(index,CENTER_SPACING);
                int x = p.x()/CENTER_SPACING, z = p.z()/CENTER_SPACING;
                if (x < g.x0() || x > g.x1() || z < g.z0() || z > g.z1()) continue;
                check(actual.reserve(g).equals(p), "no repeats or missed in-bounds coordinates");
                n++;
            }
            check(actual.capacity(g).allocated() == n && actual.capacity(g).total() == n
                    && actual.capacity(g).exhausted(), "allocate until exhausted");
            long blockedAt = actual.reservedCount();
            try {
                actual.reserve(g);
                throw new AssertionError("reused exhausted slot");
            } catch (Exhausted expected) {
                check(blockedAt == actual.reservedCount(), "no rewind during exhaustion");
            }
            check(actual.reserve(all).equals(at(blockedAt,CENTER_SPACING)), "expansion resumes forward");
        }
    }

    private static void thresholds() {
        for (int used = 0; used <= 100; used++) {
            var c = new Capacity(used,100,100-used);
            int target = used == 100 ? 100 : used >= 95 ? 95 : used >= 90 ? 90 : used >= 80 ? 80 : 0;
            check(c.stage() == target && c.prefetch() == (used < 90), "capacity warning thresholds");
        }
        check(new Capacity(0,0,0).stage() == 100, "empty border");
        long m = 1024 * 1024;
        check(DungeonCapacity.status(-1,5120,1024) == DungeonCapacity.Status.UNKNOWN, "disk read failure");
        check(DungeonCapacity.status(1024*m-1,5120,1024) == DungeonCapacity.Status.LOW, "low disk");
        check(DungeonCapacity.status(1024*m,5120,1024) == DungeonCapacity.Status.WARN, "disk warning");
        check(DungeonCapacity.status(5120*m,5120,1024) == DungeonCapacity.Status.OK, "disk recovered");
    }
}
