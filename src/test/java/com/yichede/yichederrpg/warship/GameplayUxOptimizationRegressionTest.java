package com.yichede.yichederrpg.warship;

import com.google.gson.JsonParser;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.client.SkillCatalogRules;
import com.yichede.yichederrpg.machine.*;
import com.yichede.yichederrpg.progression.LifeProgression;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Real transactional tanks plus pure routing/UI rules; no running world or client required. */
public final class GameplayUxOptimizationRegressionTest {
    public static void run() throws Exception {
        routing(); transfer(); cacheIsolation(); catalog(); breakthrough(); handbook();
    }
    private static void routing() {
        for (FluidSideMode from : FluidSideMode.values()) for (FluidSideMode to : FluidSideMode.values()) {
            require(FluidPipeRouting.canFlow(from, to) == (from.allowsExtract() && to.allowsInsert()), "all directed face combinations");
            require(from != FluidSideMode.CLOSED || !FluidPipeRouting.canFlow(from, to), "closed outbound blocks");
            require(to != FluidSideMode.CLOSED || !FluidPipeRouting.canFlow(from, to), "closed inbound blocks");
        }
        var graph = Map.of(0, List.of(1), 1, List.of(2), 2, List.of(1), 3, List.<Integer>of());
        require(FluidPipeRouting.reachable(graph, 0).equals(Set.of(0, 1, 2)), "directed path and loop");
        require(FluidPipeRouting.reachable(graph, 2).equals(Set.of(1, 2)), "one way cannot reverse");
        require(FluidPipeRouting.reachable(graph, 3).equals(Set.of(3)), "closed branch isolated");
    }
    private static SpiritMachineFluidTank tank(int capacity, int water) {
        var tank = new SpiritMachineFluidTank(1, capacity, (slot, fluid) -> true, () -> {});
        tank.setAmount(0, Fluids.WATER, water); return tank;
    }
    private static FluidTransferCycle.Port port(String storage, ResourceHandler<FluidResource> tank, boolean source, boolean target) {
        return new FluidTransferCycle.Port(storage, storage, tank, source, target);
    }
    private static FluidTransferCycle.Result move(List<FluidTransferCycle.Port> ports, int source, int target) {
        return FluidTransferCycle.transfer(ports, 1000, source, target, (a, b) -> true);
    }
    private static void transfer() {
        var source = tank(10000, 5000); var target = tank(10000, 0);
        var ports = List.of(port("source", source, true, false), port("target", target, false, true));
        require(move(ports, 0, 0).moved() == 1000 && source.amount(0) == 4000 && target.amount(0) == 1000, "unchanged 1000 mB cycle throughput");
        require(FluidTransferCycle.transfer(ports, 1000, 0, 0, (a, b) -> false).moved() == 0, "unreachable directed target blocked");
        var same = tank(10000, 2000);
        require(move(List.of(port("one", same, true, true), port("two", same, true, true)), 0, 0).moved() == 0 && same.amount(0) == 2000,
                "same handler across different faces does not waste throughput");
        var wrapper1 = new SidedFluidHandler(same, () -> FluidSideMode.AUTO);
        var wrapper2 = new SidedFluidHandler(same, () -> FluidSideMode.AUTO);
        require(move(List.of(port("same_block", wrapper1, true, true), port("same_block", wrapper2, true, true)), 0, 0).moved() == 0,
                "different sided wrappers of same block cannot self-transfer");
        var autoA = tank(10000, 500); var autoB = tank(10000, 100);
        require(move(List.of(port("a", autoA, true, true), port("b", autoB, true, true)), 0, 0).moved() == 500
                && autoA.amount(0) == 0 && autoB.amount(0) == 600, "AUTO no same-cycle bounce");
        var partial = tank(300, 0);
        require(move(List.of(port("source", source, true, false), port("partial", partial, false, true)), 0, 0).moved() == 300,
                "partial destination acceptance commits exact amount");
        var lava = tank(10000, 0); lava.setAmount(0, Fluids.LAVA, 500);
        require(move(List.of(port("source", source, true, false), port("lava", lava, false, true)), 0, 0).moved() == 0,
                "incompatible fluids never mix");
        var fairA = tank(10000, 4000); var fairB = tank(10000, 4000); var fairOut = tank(10000, 0);
        ports = List.of(port("a", fairA, true, false), port("b", fairB, true, false), port("out", fairOut, false, true));
        move(ports, 0, 0); move(ports, 1, 1);
        require(fairA.amount(0) == 3000 && fairB.amount(0) == 3000, "sources rotate fairly");
        var outA = tank(10000, 0); var outB = tank(10000, 0);
        ports = List.of(port("source", fairOut, true, false), port("a", outA, false, true), port("b", outB, false, true));
        move(ports, 0, 0); move(ports, 1, 1);
        require(outA.amount(0) == 1000 && outB.amount(0) == 1000, "destinations rotate fairly");
        List<FluidTransferCycle.Port> full = new ArrayList<>();
        List<CountingHandler> counters = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            var handler = new CountingHandler(tank(1000, 1000)); counters.add(handler);
            full.add(port("full" + i, handler, true, true));
        }
        require(move(full, 0, 0).moved() == 0, "full factory no transfer");
        require(counters.stream().mapToInt(h -> h.validations).sum() == 100, "full ports classified once per fluid, not quadratic");
        require(counters.stream().mapToInt(h -> h.inserts + h.extracts).sum() == 0, "full ports open no resource transaction");
        counters.clear(); full.clear();
        for (int i = 0; i < 100; i++) {
            var handler = new CountingHandler(tank(1000, 0)); counters.add(handler); full.add(port("empty" + i, handler, true, true));
        }
        require(move(full, 0, 0).moved() == 0 && counters.stream().mapToInt(h -> h.validations + h.inserts + h.extracts).sum() == 0,
                "empty factory does not enumerate source-target pairs");
    }
    private static void catalog() {
        for (var type : SkillType.values()) for (boolean learned : List.of(false, true)) for (boolean eligible : List.of(false, true)) {
            require(SkillCatalogRules.matches("火", "火球 FIRE", type, learned, eligible, 20, 0,
                    SkillCatalogRules.Type.ALL, SkillCatalogRules.State.ALL, SkillCatalogRules.Cost.ALL), "catalog all matches Chinese");
            require(SkillCatalogRules.matches("fire", "火球 FIRE", type, learned, eligible, 20, 0,
                    SkillCatalogRules.Type.ALL, SkillCatalogRules.State.LEARNABLE, SkillCatalogRules.Cost.MP) == (eligible && !learned), "learnable excludes known skills");
            require(SkillCatalogRules.matches("", "fire", type, learned, eligible, 0, 20,
                    SkillCatalogRules.Type.ACTIVE, SkillCatalogRules.State.ALL, SkillCatalogRules.Cost.SP) == (type == SkillType.ACTIVE), "type and SP filters intersect");
            require(SkillCatalogRules.matches("", "fire", type, learned, eligible, 0, 0,
                    SkillCatalogRules.Type.ALL, SkillCatalogRules.State.LEARNED, SkillCatalogRules.Cost.FREE) == learned, "learned and zero-cost filters");
        }
        require(!SkillCatalogRules.matches("absent", "fire", SkillType.ACTIVE, false, true, 0, 0,
                SkillCatalogRules.Type.ALL, SkillCatalogRules.State.ALL, SkillCatalogRules.Cost.ALL), "no search match");
    }
    @SuppressWarnings("unchecked")
    private static void cacheIsolation() throws Exception {
        Class<?> cacheType = Class.forName("com.yichede.yichederrpg.machine.SpiritFluidPipeNetworkManager$LevelCache");
        var cacheConstructor = cacheType.getDeclaredConstructor(); cacheConstructor.setAccessible(true);
        Object cache = cacheConstructor.newInstance();
        Class<?> networkType = Class.forName("com.yichede.yichederrpg.machine.SpiritFluidPipeNetworkManager$PipeNetwork");
        var networkConstructor = networkType.getDeclaredConstructor(Set.class, List.class, Map.class, Set.class, boolean.class);
        networkConstructor.setAccessible(true);
        BlockPos a = new BlockPos(0, 64, 0), b = new BlockPos(1000, 64, 1000);
        long chunkA = ChunkPos.pack(0, 0), borderA = ChunkPos.pack(1, 0), chunkB = ChunkPos.pack(62, 62);
        Object networkA = networkConstructor.newInstance(Set.of(a), List.of(), Map.of(a, List.of()), Set.of(chunkA, borderA), false);
        Object networkB = networkConstructor.newInstance(Set.of(b), List.of(), Map.of(b, List.of()), Set.of(chunkB), false);
        var pipesField = cacheType.getDeclaredField("byPipe"); pipesField.setAccessible(true);
        var chunksField = cacheType.getDeclaredField("byChunk"); chunksField.setAccessible(true);
        Map<BlockPos, Object> pipes = (Map<BlockPos, Object>) pipesField.get(cache);
        Map<Long, Set<Object>> chunks = (Map<Long, Set<Object>>) chunksField.get(cache);
        pipes.put(a, networkA); pipes.put(b, networkB);
        chunks.put(chunkA, new HashSet<>(Set.of(networkA))); chunks.put(borderA, new HashSet<>(Set.of(networkA)));
        chunks.put(chunkB, new HashSet<>(Set.of(networkB)));
        var invalidateAt = cacheType.getDeclaredMethod("invalidateAt", BlockPos.class); invalidateAt.setAccessible(true);
        invalidateAt.invoke(cache, a);
        require(!pipes.containsKey(a) && pipes.get(b) == networkB && chunks.size() == 1, "local edit preserves distant factory cache");
        pipes.put(a, networkA); chunks.put(chunkA, new HashSet<>(Set.of(networkA))); chunks.put(borderA, new HashSet<>(Set.of(networkA)));
        var invalidateChunk = cacheType.getDeclaredMethod("invalidateChunk", long.class); invalidateChunk.setAccessible(true);
        invalidateChunk.invoke(cache, borderA);
        require(!pipes.containsKey(a) && pipes.get(b) == networkB && chunks.size() == 1, "border chunk load invalidates only connected partial graph");
        Class<?> buildType = Class.forName("com.yichede.yichederrpg.machine.SpiritFluidPipeNetworkManager$NetworkBuild");
        var buildConstructor = buildType.getDeclaredConstructor(BlockPos.class); buildConstructor.setAccessible(true);
        var buildingField = cacheType.getDeclaredField("building"); buildingField.setAccessible(true);
        buildingField.set(cache, buildConstructor.newInstance(a));
        invalidateAt.invoke(cache, b);
        require(buildingField.get(cache) != null, "unrelated edit preserves pending rebuild");
        invalidateChunk.invoke(cache, chunkA);
        require(buildingField.get(cache) == null, "chunk unload cancels affected pending rebuild");
    }
    private static void breakthrough() {
        require(LifeProgression.channelRejection(true, false, false, false, true).isEmpty(), "grounded alive player may start");
        require(LifeProgression.channelRejection(true, false, false, false, false).equals("must_land"), "airborne has actionable reason");
        require(LifeProgression.channelRejection(true, false, false, true, true).equals("must_dismount"), "rider has actionable reason");
        require(LifeProgression.channelRejection(true, false, true, false, true).equals("must_awake"), "sleeping has actionable reason");
        require(LifeProgression.channelRejection(false, false, false, false, true).equals("unavailable"), "dead disallowed");
        require(LifeProgression.channelRejection(true, true, false, false, true).equals("unavailable"), "spectator disallowed");
    }
    private static void handbook() throws Exception {
        Path root = Path.of("src/main/resources/assets/yichederrpg/adventure_handbook");
        for (String name : List.of("core.json", "items.json", "sources_and_flow.json", "equipment_and_charms.json", "spirit_energy_guide.json")) {
            String text = Files.readString(root.resolve(name));
            require(JsonParser.parseString(text).getAsJsonObject().getAsJsonArray("entries").size() > 0, "valid handbook " + name);
            require(!text.contains("spirit_tempering_table") && !text.contains("完成進階任務") && !text.contains("選擇進階任務"), "no retired acquisition guide " + name);
        }
        require(Files.readString(root.resolve("spirit_energy_guide.json")).contains("任一端關閉就斷路"), "handbook explains pipe edge semantics");
    }
    private static final class CountingHandler implements ResourceHandler<FluidResource> {
        final ResourceHandler<FluidResource> delegate; int validations, inserts, extracts;
        CountingHandler(ResourceHandler<FluidResource> delegate) { this.delegate = delegate; }
        public int size() { return delegate.size(); }
        public FluidResource getResource(int slot) { return delegate.getResource(slot); }
        public long getAmountAsLong(int slot) { return delegate.getAmountAsLong(slot); }
        public long getCapacityAsLong(int slot, FluidResource resource) { return delegate.getCapacityAsLong(slot, resource); }
        public boolean isValid(int slot, FluidResource resource) { validations++; return delegate.isValid(slot, resource); }
        public int insert(int slot, FluidResource resource, int amount, TransactionContext transaction) { inserts++; return delegate.insert(slot, resource, amount, transaction); }
        public int extract(int slot, FluidResource resource, int amount, TransactionContext transaction) { extracts++; return delegate.extract(slot, resource, amount, transaction); }
    }
}
