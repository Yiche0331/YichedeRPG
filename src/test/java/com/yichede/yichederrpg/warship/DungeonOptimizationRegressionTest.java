package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.dungeon.*;
import com.yichede.yichederrpg.worldevent.WorldBossEventSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import java.nio.file.*;
import java.util.*;

/** Codec/policy/actual block plans and production wiring; no server, client or user world. */
public final class DungeonOptimizationRegressionTest {
    private static int checks;
    private static void require(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    public static void run() throws Exception {
        var provider = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        UUID player = UUID.randomUUID(), other = UUID.randomUUID();
        var ledger = new RewardReceiptScopes();
        List<UUID> scopes = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) scopes.add(ledger.allocate());
        // A long-running first scope must not prevent compression of thousands of later completions.
        for (int i = 1; i < scopes.size(); i++) ledger.close(scopes.get(i));
        require(!ledger.closed(scopes.getFirst()) && ledger.tombstoneCount() == 1, "out-of-order closures are one range");
        ledger = RewardReceiptScopes.load(ledger.save());
        for (int i = 1; i < scopes.size(); i++) require(ledger.closed(scopes.get(i)), "closed range survives reload");
        ledger.close(scopes.getFirst());
        require(ledger.tombstoneCount() == 0, "contiguous closures collapse to high-water mark");
        require(ledger.closed(scopes.getFirst()) && ledger.closed(scopes.getLast()), "compaction never reopens scopes");
        UUID open = ledger.allocate(), abandoned = ledger.allocate();
        ledger.closeAllExcept(Set.of(open));
        require(!ledger.closed(open) && ledger.closed(abandoned), "restart cleanup preserves active world boss only");
        UUID legacy = UUID.randomUUID(); ledger.close(legacy);
        require(RewardReceiptScopes.load(ledger.save()).closed(legacy), "legacy UUID retains permanent compact tombstone");
        UUID future = new UUID(open.getMostSignificantBits(), abandoned.getLeastSignificantBits() + 10);
        ledger.observe(future);
        require(!ledger.closed(future), "session saved ahead of allocator can recover without losing refund");
        require(ledger.closed(scopes.getFirst()), "observing stale IDs cannot reopen old closure");

        DungeonLootSavedData loot = new DungeonLootSavedData();
        UUID scope = loot.allocateReceiptScope();
        require(loot.grantOnce(player, scope + "/world_boss", List.of(new ItemStack(Items.DIAMOND, 3))), "initial reward");
        CompoundTag beforeClose = loot.save(new CompoundTag(), provider);
        require(!DungeonLootSavedData.load(beforeClose, provider).grantOnce(player, scope + "/world_boss",
                List.of(new ItemStack(Items.DIAMOND, 3))), "partial settlement replay uses durable receipt");
        loot.retireReceipts(scope);
        require(loot.receiptCount() == 0 && loot.scopeTombstoneCount() == 0, "finished detailed receipts removed safely");
        var restored = DungeonLootSavedData.load(loot.save(new CompoundTag(), provider), provider);
        require(!restored.grantOnce(player, scope + "/world_boss", List.of(new ItemStack(Items.DIAMOND, 3))), "closed scope blocks same award");
        require(!restored.grantOnce(other, scope + "/refund", List.of(new ItemStack(Items.EMERALD))), "closed scope blocks a different stale-session award");
        require(restored.getLoot(player).stream().mapToInt(ItemStack::getCount).sum() == 3, "compaction preserves loot");
        UUID active = restored.allocateReceiptScope(), stale = restored.allocateReceiptScope();
        restored.grantOnce(player, active + "/a", List.of(new ItemStack(Items.STONE)));
        restored.grantOnce(player, stale + "/a", List.of(new ItemStack(Items.STONE)));
        restored.compactRecoveredReceipts(Set.of(active));
        require(restored.receiptCount() == 1, "startup only retains active receipt details");
        require(restored.grantOnce(player, active + "/b", List.of(new ItemStack(Items.STONE))), "active world scope can continue");
        require(!restored.grantOnce(player, stale + "/b", List.of(new ItemStack(Items.STONE))), "orphan replay rejected");

        Path disk = Files.createTempDirectory(Path.of("build"), "settlement-verification-");
        Path dataFile = DungeonLootSavedData.TYPE.id().withSuffix(".dat").resolveAgainst(disk.resolve("data"));
        Files.createDirectories(dataFile.getParent());
        try {
            try { SettlementDiskVerifier.requireClosedScope(disk, DungeonLootSavedData.TYPE.id(), scope);
                throw new AssertionError("missing disk commit accepted"); } catch (java.io.IOException expected) { checks++; }
            CompoundTag file = new CompoundTag(); file.put("data", beforeClose);
            net.minecraft.nbt.NbtIo.writeCompressed(file, dataFile);
            try { SettlementDiskVerifier.requireClosedScope(disk, DungeonLootSavedData.TYPE.id(), scope);
                throw new AssertionError("receipt but unclosed snapshot accepted"); } catch (java.io.IOException expected) { checks++; }
            file.put("data", loot.save(new CompoundTag(), provider));
            net.minecraft.nbt.NbtIo.writeCompressed(file, dataFile);
            SettlementDiskVerifier.requireClosedScope(disk, DungeonLootSavedData.TYPE.id(), scope); checks++;
            UUID neverIssued = new UUID(scope.getMostSignificantBits(), scope.getLeastSignificantBits() + 100);
            try { SettlementDiskVerifier.requireClosedScope(disk, DungeonLootSavedData.TYPE.id(), neverIssued);
                throw new AssertionError("future scope falsely marked durable"); } catch (java.io.IOException expected) { checks++; }
            Files.write(dataFile, new byte[]{0, 1, 2});
            try { SettlementDiskVerifier.requireClosedScope(disk, DungeonLootSavedData.TYPE.id(), scope);
                throw new AssertionError("corrupt disk commit accepted"); } catch (java.io.IOException expected) { checks++; }
        } finally {
            Files.deleteIfExists(dataFile);
            Files.deleteIfExists(dataFile.getParent()); Files.deleteIfExists(disk.resolve("data")); Files.deleteIfExists(disk);
        }

        WorldBossEventSavedData event = new WorldBossEventSavedData();
        event.createEvent(BlockPos.ZERO, 10, active); event.beginAssembly(10, 100, 1);
        event.beginCombat(20, 24_020, UUID.randomUUID());
        event.recordDamage(player, 2500); event.recordDamage(player, Double.NaN);
        for (int i = 0; i < 65; i++) event.recordParticipation(other);
        event = WorldBossEventSavedData.load(event.save(new CompoundTag(), provider), provider);
        require(event.state() == WorldBossEventSavedData.State.ACTIVE && event.contribution(player) == 2500, "boss damage survives restart");
        require(event.participationSeconds(other) == 65 && event.participants().size() == 2, "support time/eligibility survive restart");
        event.beginSettlement(true); event.beginSettlement(false);
        event.recordDamage(player, 500); event.recordParticipation(other);
        event = WorldBossEventSavedData.load(event.save(new CompoundTag(), provider), provider);
        require(event.state() == WorldBossEventSavedData.State.SETTLING && event.settlementSuccess(), "settlement outcome persists and cannot flip");
        require(event.contribution(player) == 2500 && event.participationSeconds(other) == 65, "late combat cannot change frozen settlement");
        event.clearEvent(30_000); require(event.participants().isEmpty(), "new event cannot inherit old participants");

        TerrainLeaseTest.run();
        com.yichede.yichederrpg.hubraid.DefenseScanTest.run(provider);
        for (int tick = 0; tick < 500; tick++) {
            var budget = new TerrainTickBudget(); int slices = 0;
            while (budget.hasSlice()) { budget.consumeSlice(); slices++; }
            require(slices * BudgetedTerrainWork.SLICE == BudgetedTerrainWork.EDITS_PER_TICK, "global tick has fixed write budget");
            try { budget.consumeSlice(); throw new AssertionError("overflow accepted"); } catch (IllegalStateException expected) { checks++; }
            require(budget.requestChunk() && budget.requestChunk() && !budget.requestChunk(), "global preload request cap");
        }
        for (long ms : new long[]{0,35,36,45,46,85}) {
            int total = ms > 45 ? 384 : ms > 35 ? 640 : 768;
            int requests = ms > 45 ? 2 : ms > 35 ? 3 : 4;
            for (int foreground : new int[]{0,1,180,512,640,700}) {
                var shared = new TerrainTickBudget(ms * 1_000_000, true, true);
                int claimed = shared.claimPreparation(foreground);
                require(claimed == Math.min(total - 128, foreground), "player work and reserved slice");
                require(shared.hasSlice(), "background progress on a saturated tick");
                int started = 0;
                while (shared.requestPreparationChunk(started, 4)) started++;
                require(started == requests - 1 && shared.requestChunk() && !shared.requestChunk(), "bounded request split");
                while (shared.hasSlice()) shared.consumeSlice();
                require(shared.editsUsed() <= total && shared.editsUsed() > total - 128, "combined cap");
                var alone = new TerrainTickBudget(ms * 1_000_000, false, false);
                require(alone.claimPreparation(foreground) == Math.min(total, foreground), "no fake reservation");
                require(!alone.requestPreparationChunk(4, 4), "actual shared in-flight cap");
            }
        }
        for (int offset : new int[]{-8191, -16, -1, 0, 15, 8191}) {
            BlockPos center = new BlockPos(offset, 80, offset);
            var chunks = new HashSet<>(BudgetedTerrainWork.chunks(offset, offset, 13));
            for (var theme : DungeonEncounterLayouts.Theme.values())
                for (var edit : DungeonEncounterLayouts.create(theme, center))
                    require(chunks.contains(ChunkPos.containing(edit.pos())), "complete minor footprint preloaded including negative boundaries");
            var caveChunks = new HashSet<>(BudgetedTerrainWork.chunks(offset, offset, 28));
            for (var edit : AncientCaveArenaLayout.createPlacements(center))
                require(caveChunks.contains(ChunkPos.containing(edit.pos())), "complete cave fallback footprint preloaded");
        }
        Set<String> names = new HashSet<>();
        for (String type : List.of("plains", "desert", "ice", "nether")) {
            require(names.add(DungeonTailBossMechanics.name(type)), "boss has a distinct identity");
            require(!DungeonTailBossMechanics.hits(type, 30, 0, 30), "escape is always possible");
            require(!DungeonTailBossMechanics.hits(type, 0, 5, 5), "telegraph respects vertical reach");
        }
        require(DungeonTailBossMechanics.hits("plains", 0, 0, 8) && !DungeonTailBossMechanics.hits("plains", 3, 0, 8), "line attack sideways escape");
        require(!DungeonTailBossMechanics.hits("desert", 0, 0, 0) && DungeonTailBossMechanics.hits("desert", 5, 0, 0), "sand ring inside safe");
        require(DungeonTailBossMechanics.hits("ice", 0, 0, 5) && !DungeonTailBossMechanics.hits("ice", 3, 0, 3), "ice cross diagonal escape");
        require(DungeonTailBossMechanics.hits("nether", 8, 0, 0) && !DungeonTailBossMechanics.hits("nether", 5, 0, 5), "magma cross diagonal escape");
        for (int difficulty = 0; difficulty < 3; difficulty++) require(DungeonTailBossMechanics.warningTicks(difficulty) >= 40, "at least two seconds warning");

        String root = "src/main/java/com/yichede/yichederrpg/";
        String boss = Files.readString(Path.of(root + "worldevent/WorldBossEventManager.java"));
        String rewards = Files.readString(Path.of(root + "dungeon/DungeonRewards.java"));
        int grant = boss.indexOf("if (data.settlementSuccess()) grantRewards(overworld, data)");
        int save = boss.indexOf("settlementSave = DungeonAPI.get().rewards().closeAndSave(overworld, scope)");
        int wait = boss.indexOf("if (!settlementSave.isDone()) return;");
        int retry = boss.indexOf("if (settlementSave.isCompletedExceptionally())");
        require(grant >= 0 && grant < save && save < wait && wait < retry && retry < boss.indexOf("data.clearEvent(")
                && boss.contains("loot.grantOnce(overworld, id, scope, rewards)")
                && !boss.contains("DungeonLootSavedData"), "durable settlement barrier before cleanup");
        int retire = rewards.indexOf("retireReceipts(scope)");
        int persist = rewards.indexOf("scheduleSave().thenRunAsync");
        require(rewards.contains("grantOnce(player, scope + \"/world_boss\", rewards)")
                && retire >= 0 && retire < persist && persist < rewards.indexOf("SettlementDiskVerifier.requireClosedScope"),
                "receipt key and durable close/save/verify order");
        require(!boss.contains("CONTRIBUTION") && !boss.contains("PARTICIPATION_SECONDS"), "no volatile contribution journal");
        String encounter = Files.readString(Path.of(root + "dungeon/DungeonEncounterManager.java"));
        require(encounter.split(java.util.regex.Pattern.quote("if (!canInteract(player, info)) return true;"), -1).length == 3, "both mutation entrypoints own authorization");
        require(!encounter.contains("level.getChunk(") && !encounter.contains("placeImmediately("), "encounter mutation has no blocking chunk or full-layout fallback");
        String queue = Files.readString(Path.of(root + "dungeon/BudgetedTerrainWork.java"));
        String dispatcher = Files.readString(Path.of(root + "dungeon/DungeonEventHandler.java"));
        String manager = Files.readString(Path.of(root + "dungeon/DungeonManager.java"));
        require(dispatcher.contains("DungeonManager.tick(server, budget)") && dispatcher.contains("BudgetedTerrainWork.tick(server, budget)")
                && manager.contains("work.claimPreparation(") && queue.contains("budget.consumeSlice()")
                && queue.contains("budget.requestChunk()"), "entries, pool and encounter share counters");
        String bridge = Files.readString(Path.of(root + "platform/TerrainChunkBridge.java"));
        String hub = Files.readString(Path.of(root + "hubraid/HubRaidManager.java"));
        String probe = Files.readString(Path.of(root + "hubraid/DefenseChunkProbe.java"));
        for (String source : List.of(manager, queue, hub, probe, bridge))
            require(!source.contains(".getChunkFuture("), "26.4.1 getChunkFuture blocks on the server thread");
        require(bridge.contains(".addTicketAndLoadWithRadius(") && queue.contains(".addTicketAndLoadWithRadius(")
                && manager.contains("TerrainChunkBridge.preload("), "FULL loading tickets without managedBlock");
        var waiting = new java.util.concurrent.CompletableFuture<Object>();
        require(!com.yichede.yichederrpg.platform.TerrainChunkBridge.failed(waiting), "unfinished load must not block");
        waiting.cancel(false);
        require(com.yichede.yichederrpg.platform.TerrainChunkBridge.failed(waiting), "cancelled load");
        require(com.yichede.yichederrpg.platform.TerrainChunkBridge.failed(java.util.concurrent.CompletableFuture.completedFuture(
                net.minecraft.server.level.ChunkResult.error("unloaded"))), "chunk error recognized");
        require(!com.yichede.yichederrpg.platform.TerrainChunkBridge.failed(java.util.concurrent.CompletableFuture.completedFuture(
                net.minecraft.server.level.ChunkResult.of(List.of()))), "loaded chunk");
        require(!manager.contains("level.getChunk(") && !manager.contains("future.join()")
                && manager.contains("sample.ready(level,"), "outer samples wait asynchronously");
        require(queue.contains("job.level.getChunkSource().getChunkNow(") && !queue.contains("job.level.hasChunk(") && !queue.contains(".join()") && queue.contains("job.release()"), "nonblocking loaded-chunk checks and ticket release");
        require(boss.contains("BudgetedTerrainWork.submit") && boss.contains("scope.equals(preparedArena)"), "world arena budgeted and readiness gates combat");
        System.out.println("Dungeon optimization regression assertions: " + checks);
    }
}
