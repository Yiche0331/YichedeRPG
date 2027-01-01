package com.yichede.yichederrpg.dungeon;

import com.google.gson.JsonParser;
import com.yichede.yichederrpg.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static com.yichede.yichederrpg.dungeon.DungeonBounds.*;
import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.*;
import static com.yichede.yichederrpg.dungeon.DungeonWorldFixture.SEED;

public final class DungeonWorldTest {
    private static int checks;
    private static void require(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) throws Exception {
        var f = DungeonWorldFixture.boot();
        HubTerrainTest.verify(f);
        DungeonHookTest.verify();
        DungeonDemandTest.verify();
        DungeonPoolScheduleTest.verify();
        schemas(f);
        geometry();
        DragonNestTest.verify(f);
        movement();
        clocks();
        seeds(f);
        for (Theme theme : Theme.values()) terrain(f, theme);
        ArenaTerrainTest.verify(f);
        System.out.println("PASS bounded dungeon generation + clocks + containment: " + checks + " offline checks");
    }

    private static void schemas(DungeonWorldFixture f) throws Exception {
        int bounded = 0, arenas = 0;
        try (var paths = Files.list(DungeonWorldFixture.DIMENSIONS)) {
            for (var file : paths.filter(p -> p.getFileName().toString().startsWith("dungeon_")).toList()) {
                String name = file.getFileName().toString().replaceFirst("^dungeon_", "").replace(".json", "");
                require(!name.matches("end_\\d+"), "legacy dimension not registered");
                var json = f.json(name);
                var generator = f.decode(json);
                if (name.equals("herb_realm") || name.equals("ancient_cave")) {
                    require(generator instanceof ArenaChunkGenerator && json.getAsJsonObject("settings").getAsJsonArray("layers").isEmpty(), name);
                    var round = ChunkGenerator.CODEC.encodeStart(f.ops, generator).getOrThrow().getAsJsonObject();
                    require(round.get("arena").getAsString().equals(name) && f.decode(round) instanceof ArenaChunkGenerator, name + " codec");
                    var broken = json.deepCopy();
                    broken.addProperty("arena", "unknown");
                    require(ChunkGenerator.CODEC.parse(f.ops, broken).error().isPresent(), "unknown arena");
                    broken = json.deepCopy();
                    broken.getAsJsonObject("settings").addProperty("biome", "minecraft:plains");
                    require(ChunkGenerator.CODEC.parse(f.ops, broken).error().isPresent(), "non-void arena");
                    arenas++;
                } else {
                    require(generator instanceof DungeonChunkGenerator, name);
                    var round = ChunkGenerator.CODEC.encodeStart(f.ops, generator).getOrThrow().getAsJsonObject();
                    require(round.get("theme").getAsString().equals(name.replaceFirst("_\\d+$", "")), name + " theme");
                    require(f.decode(round) instanceof DungeonChunkGenerator, name + " codec");
                    require(round.get("settings").equals(json.get("settings")), "unchanged noise preset");
                    bounded++;
                }
            }
        }
        require(bounded == 7 && arenas == 2, "nine dungeon level stems");
        var broken = f.json("plains"); broken.addProperty("theme", "unknown");
        require(ChunkGenerator.CODEC.parse(f.ops, broken).error().isPresent(), "unknown theme rejected");
        for (String language : List.of("zh_tw", "zh_cn", "en_us")) {
            var lang = JsonParser.parseString(Files.readString(Path.of("build/resources/main/assets/yichederrpg/lang/" + language + ".json"))).getAsJsonObject();
            for (String key : List.of("approach", "near", "danger", "return", "debug_on", "debug_off", "debug_unavailable"))
                require(lang.has("message.yichederrpg.dungeon_boundary_" + key), language + key);
            for (String key : List.of("extracted","dragon_unavailable","world_unavailable","outside_border","sites_full","disk_low","disk_unknown"))
                require(lang.has("message.yichederrpg.dungeon_" + key), language + key);
            require(!lang.has("message.yichederrpg.dungeon_end_pool_full"), "retired fixed-pool message");
            require(lang.get("message.yichederrpg.dungeon_dragon_defeated_closing").getAsString().contains("%s"), "dynamic clock " + language);
        }
    }

    private static void geometry() {
        var regular = new DungeonBounds(Theme.PLAINS);
        var outer = new DungeonBounds(Theme.END_OUTER);
        var dragon = new DungeonBounds(Theme.END);
        int spacing = CENTER_SPACING + 2 * OUTER_SEARCH;
        for (int i = 0; i < 512; i++) {
            var slot = at(i, CENTER_SPACING);
            var f = new Frame(slot.x(), slot.z());
            require(f.equals(regular.at(slot.x() - 1056, slot.z() + 1056)), "signed grid");
            require(dragon.at(slot.x() + DRAGON_LANDING_X, slot.z()).equals(f), "dragon altar per slot");
            if (i == 0) continue;
            var base = at(i, spacing);
            int dx = (i & 1) == 0 ? 320 : -320, dz = (i & 2) == 0 ? 320 : -320;
            int x = base.x() + dx, z = base.z() + dz;
            require(outer.band(new ChunkPos(x >> 4, z >> 4)) == Band.INTERIOR, "landing probe untrimmed");
            outer.anchorIsland(x,z);
            require(outer.at(base.x(), base.z()).equals(new Frame(x,z)), "selected outer center");
            require(outer.band(new ChunkPos((x + 1056) >> 4, z >> 4)) == Band.VOID, "translated outer cutoff");
            require(outer.band(new ChunkPos((x + 1024) >> 4, z >> 4)) == Band.RIM, "outer buffer");
        }
        require(dragon.band(new ChunkPos(60,0)) == Band.CROSSING
                && dragon.band(new ChunkPos(61,0)) == Band.RIM && dragon.band(new ChunkPos(-67,0)) == Band.VOID, "centered dragon border");
        require(regular.band(new ChunkPos(66,0)) == Band.VOID && regular.band(new ChunkPos(-67,0)) == Band.VOID, "negative edge");
        require(regular.band(new ChunkPos(59,0)) == Band.INTERIOR, "last full chunk");
        try {
            outer.anchorIsland(spacing, 0);
            throw new AssertionError("moving published anchor");
        } catch (IllegalStateException expected) { checks++; }
        for (Frame frame : List.of(regular.at(-4096, 4096), dragon.at(0,0))) {
            for (int x = -68; x <= 68; x++) for (int z = -68; z <= 68; z++) {
                var pos = new ChunkPos((frame.x() >> 4) + x, (frame.z() >> 4) + z);
                double min = Double.POSITIVE_INFINITY, max = 0;
                for (int i = 0; i < 256; i++) {
                    double d = frame.distance(pos.getMinBlockX() + (i & 15), pos.getMinBlockZ() + (i >> 4));
                    min = Math.min(min, d); max = Math.max(max, d);
                }
                Band expected = min > 1056 ? Band.VOID : min >= 976 ? Band.RIM : max >= 960 ? Band.CROSSING : Band.INTERIOR;
                require(frame.band(pos) == expected, "chunk must not clip a playable column");
            }
        }
        int[] counts = new int[4];
        for (int x=50; x<=76; x++) for (int z=-13; z<=13; z++)
            if (ChunkTrackingView.isInViewDistance(63,0,10,x,z)) counts[regular.band(new ChunkPos(x,z)).ordinal()]++;
        require(Arrays.equals(counts, new int[]{100,40,105,140}), "edge view: " + Arrays.toString(counts));
    }

    private static DungeonSavedData.InstanceInfo instance(String type, boolean open) {
        return new DungeonSavedData.InstanceInfo(UUID.randomUUID(), type, "test:world", 0, -4096, 4096, 100, 0, open, false);
    }

    private static void movement() {
        require(DungeonBoundary.shouldWarn(3,1,12,111),"fast flight skips to danger");
        require(!DungeonBoundary.shouldWarn(3,3,13,52) && !DungeonBoundary.shouldWarn(2,3,14,52),"no warning spam");
        require(DungeonBoundary.shouldWarn(3,3,52,52),"repeat after cooldown");
        var info = instance("plains", false);
        for (int radius : List.of(959,960,991,992,1015,1016,1023,1024,1025,1152,1153)) {
            require(DungeonBoundary.warningBand(radius * radius) == (radius < 960 ? 0 : radius < 992 ? 1 : radius < 1016 ? 2 : 3), "warning");
            require(DungeonLimits.inside(info,-4096+radius,80,4096,false) == (radius <= 1024), "playable radius");
            require(DungeonLimits.inside(info,-4096+radius,80,4096,true) == (radius <= 1152), "bounded inspection");
        }
        require(!DungeonLimits.inside(info, Double.NaN, 80, 0, false), "nonfinite");
        require(!DungeonLimits.inside(info, -4096, 321, 4096, false), "altitude");
        require(!DungeonLimits.inside(info, -4096, -66, 4096, false), "floor");
        require(!DungeonLimits.inside(info, -4096+725, 80, 4096+725, false), "diagonal");
        var hull = new AABB(-3084,80,4094,-3072.25,90,4098);
        Vec3 climb = new Vec3(.8,.15,0);
        require(DungeonLimits.clipShip(info,hull,climb).equals(new Vec3(0,.15,0)), "block forward not vertical");
        require(DungeonLimits.clipShip(info,hull.move(1,0,0),climb.scale(-1)).equals(climb.scale(-1)), "return inward");
        require(DungeonLimits.clipShip(info,hull,new Vec3(1,-.08,0)).y == -.08, "preserve disabled descent");
        require(DungeonLimits.contains(info,hull) && !DungeonLimits.contains(info,hull.inflate(1)), "turning corners");
        for (var type : List.of("herb_realm", "ancient_cave")) {
            var arena = instance(type, false);
            for (int i = -5; i <= 46; i++) {
                if (i > 43 && type.equals("ancient_cave")) continue;
                require(DungeonLimits.inside(arena, -4095.5, 81, 4096.5 + i,false), "walkable approach " + i);
            }
            require(!DungeonLimits.inside(arena,-4095.5,71,4246.5,false), "cannot skip seals");
        }
        var garden = instance("herb_realm",true);
        require(DungeonLimits.inside(garden, -4095.5,70.1,4234.9,false), "opened field portal");
        var ship = new AABB(-4096,71,4129,-4095,75,4130);
        var acrossGap = ship.move(0,0,116);
        require(DungeonLimits.contains(garden, ship) && DungeonLimits.contains(garden, acrossGap), "individual landings");
        require(!DungeonLimits.contains(garden, ship.minmax(acrossGap)), "no refit across garden void");
        require(!DungeonLimits.allowsMotion(garden,ship,acrossGap), "no vessel bypass of portal");
        require(!DungeonLimits.allowsMotion(garden,ship,ship.move(12,0,-22)), "inward is not a shortcut through walls");
        require(DungeonLimits.clipShip(garden,ship.move(0,11,0),new Vec3(0,1,0)).equals(Vec3.ZERO), "protect local roof");
        var cave = instance("ancient_cave",false);
        var bridge = new AABB(-4097,81,4096,-4094,83,4126);
        require(DungeonLimits.contains(cave,bridge), "narrow vessel fits approach");
        require(!DungeonLimits.contains(cave,bridge.inflate(2,0,0)), "cannot bridge narrow passage with wide hull");
        require(!DungeonLimits.allowsMotion(info,hull,hull.inflate(1)), "unapproved turn outside rim");
        require(DungeonLimits.allowsMotion(info,hull.inflate(1),hull), "turn back inside rim");
    }

    private static void clocks() {
        for (var type : List.of("plains","herb_realm","ancient_cave","end","end_outer")) {
            var session = new CompoundTag();
            session.putString("state","BOSS");
            long started = 10_000L, victory = started + 1_799_000L;
            require(DungeonSessions.beginExtraction(session, type, started, victory), "first victory");
            long deadline = session.getLongOr("extractUntil",-1);
            require(deadline == victory + ("end".equals(type) ? 300_000L : 1_000L), "late victory " + type);
            require(!DungeonSessions.beginExtraction(session, type, started, victory + 5_000L), "duplicate victory");
            require(session.getLongOr("extractUntil",-1) == deadline, "cannot renew");
            int seconds = "end".equals(type) || "herb_realm".equals(type) ? 300 : 120;
            require(DungeonRules.extractionDeadline(type, started, started + 60_000L) == started + 60_000L + seconds*1000L, "early victory");
        }
        require(!DungeonSessions.beginExtraction(null,"end",0,0), "no orphan countdown");
        require(!DungeonSessions.beginExtraction(new CompoundTag(),"end",0,0), "not before activation");
    }

    @SuppressWarnings("unchecked")
    private static void seeds(DungeonWorldFixture f) throws Exception {
        var generator = f.decode(f.json("plains"));
        var stem = new LevelStem(f.registries.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(BuiltinDimensionTypes.OVERWORLD),
                generator, OptionalLong.of(1234));
        var key = ModDimensions.DUNGEON_PLAINS_LEVEL;
        var field = DungeonManager.class.getDeclaredField("TERRAIN_SEEDS");
        field.setAccessible(true);
        var seeds = (Map<net.minecraft.resources.ResourceKey<Level>, Long>)field.get(null);
        require(DungeonManager.terrainStem(key,stem) == stem, "unclean dimension unchanged");
        try {
            seeds.put(key,SEED);
            var first = DungeonManager.terrainStem(key,stem);
            for (var other : List.of(Level.OVERWORLD,Level.NETHER,Level.END,ModDimensions.RPG_HUB_LEVEL,ModDimensions.DUNGEON_RIFT_LEVEL,
                    com.yichede.yichederrpg.warship.WarshipDimensions.MACHINE_SPACE))
                require(DungeonManager.terrainStem(other,stem) == stem, "unrelated seed " + other);
            seeds.clear();
            seeds.put(key,SEED+1);
            var second = DungeonManager.terrainStem(key,stem);
            require(first.seedOverride().orElseThrow() == SEED && second.seedOverride().orElseThrow() == SEED+1, "independent starts");
            require(stem.seedOverride().orElseThrow() == 1234 && first.generator() == generator && first.type() == stem.type(), "registry unchanged");
            var pos = new ChunkPos(0,0);
            var a = f.build(pos,generator,f.state(generator,first.seedOverride().orElseThrow()));
            var b = f.build(pos,generator,f.state(generator,second.seedOverride().orElseThrow()));
            require(!equalBlocks(a,b), "new terrain, same coordinates");
            var outer = ModDimensions.DUNGEON_END_OUTER_LEVEL;
            var template = new LevelStem(stem.type(), f.decode(f.json("end_outer")), OptionalLong.empty());
            seeds.put(outer, SEED);
            var worldA = (DungeonChunkGenerator)DungeonManager.terrainStem(outer, template).generator();
            worldA.anchorIsland(4736 + 240, 0);
            seeds.put(outer, SEED + 1);
            var worldB = (DungeonChunkGenerator)DungeonManager.terrainStem(outer, template).generator();
            worldB.anchorIsland(4736 - 240, 0);
            var probe = new ChunkPos((4736 + 1024) >> 4, 0);
            require(worldA.band(probe) == DungeonBounds.Band.INTERIOR && worldB.band(probe) == DungeonBounds.Band.VOID,
                    "independent island placement after restarting with one registry");
            require(((DungeonChunkGenerator)template.generator()).band(probe) == DungeonBounds.Band.RIM, "no mutation of island template");
        } finally { seeds.clear(); }
    }

    private static boolean equalBlocks(ProtoChunk a, ProtoChunk b) {
        for (int s=0; s<a.getSections().length; s++) {
            if (a.getSection(s).hasOnlyAir() && b.getSection(s).hasOnlyAir()) continue;
            for (int x=0;x<16;x++) for (int z=0;z<16;z++) for (int y=0;y<16;y++)
                if (a.getSection(s).getBlockState(x,y,z) != b.getSection(s).getBlockState(x,y,z)) return false;
        }
        return true;
    }

    private static void terrain(DungeonWorldFixture f, Theme theme) throws Exception {
        var generator = (DungeonChunkGenerator) f.decode(f.json(theme.getSerializedName()));
        var state = f.state(generator, SEED);
        var original = new NoiseBasedChunkGenerator(generator.getBiomeSource(), generator.generatorSettings());
        var previous = f.state(original, SEED);
        var geometry = new DungeonBounds(theme);
        int cx = theme == Theme.END_OUTER ? -4736 + 320 : -4096;
        int cz = theme == Theme.END_OUTER ? -320 : 0;
        if (theme == Theme.END_OUTER) { generator.anchorIsland(cx,cz); geometry.anchorIsland(cx,cz); }
        var frame = geometry.at(cx,cz);
        for (var category : net.minecraft.world.entity.MobCategory.values())
            require(generator.getMobsAt(null, null, category, new BlockPos(cx + 1024, 80, cz)).isEmpty(), "no buffer spawns");
        var pos = new ChunkPos(cx >> 4, cz >> 4);
        if (theme == Theme.END)
            require(f.build(pos, generator, state).getBlockState(new BlockPos(cx,63,cz)).is(net.minecraft.world.level.block.Blocks.BEDROCK),
                    "local altar instead of vanilla island");
        else require(equalBlocks(f.build(pos, generator, state),f.build(pos,original,previous)), "interior block identity " + theme);
        var mixed = new ChunkPos((cx+950)>>4, (cz + 50) >> 4);
        for (int i=0; i<6 && generator.band(mixed)!=Band.CROSSING; i++)
            mixed = new ChunkPos(mixed.x(),mixed.z()+1);
        require(generator.band(mixed) == Band.CROSSING, "mixed test coordinate " + theme);
        var a = f.build(mixed,generator,state); var b = f.build(mixed,original,previous);
        var cursor = new BlockPos.MutableBlockPos();
        for (int i=0; i<256; i++) {
            int x = mixed.getMinBlockX() + (i & 15), z = mixed.getMinBlockZ() + (i >> 4);
            if (frame.distance(x,z) >= TRANSITION) continue;
            for (int y = a.getMinY(); y <= a.getMaxY(); y++) {
                cursor.set(x,y,z);
                require(theme == Theme.END ? a.getBlockState(cursor).isAir()
                        : a.getBlockState(cursor) == b.getBlockState(cursor), "crossing inner column");
            }
        }
        for (int offset : new int[]{1000,1024,1049,1072,1200}) {
            var p = new ChunkPos((cx + offset) >> 4,cz >> 4);
            var c = f.build(p,generator,state);
            require(c.getNoiseBiomeChunk()!=null && c.getBiome(p.getMinBlockX(),0,p.getMinBlockZ())!=null,"biome data");
            require(generator.createStructures(null,null,null,c,null,null).join() == c,"no outside starts");
            generator.createReferences(null,null,c); generator.applyBiomeDecoration(null,c,null);
            if (offset >= 1072) require(c.getHighestFilledSectionIndex() == -1,"outside is entirely empty");
            for(int i=0; i<256; i++) {
                int x=p.getMinBlockX()+(i&15),z=p.getMinBlockZ()+(i>>4);
                var column = generator.getBaseColumn(x,z,f.height,state);
                require(column.topBlockY() == c.getHeight(Heightmap.Types.WORLD_SURFACE,x,z), "query agrees with terrain: " + theme);
                if (frame.distance(x,z)>VISUAL_LIMIT)
                    require(column.topBlockY()<c.getMinY(),"no outside block");
                else if (theme != Theme.END && theme != Theme.END_OUTER)
                    require(column.topBlockY()>=31-4,"continuous rim");
            }
        }
        System.out.println("PASS: " + theme + " interior, mixed columns, buffer, void and heightmaps");
    }
}
