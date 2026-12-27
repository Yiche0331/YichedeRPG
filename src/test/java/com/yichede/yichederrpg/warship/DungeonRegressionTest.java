package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.dungeon.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.*;
import java.util.*;

/** Runs inside the existing offline registry fixture; no world or client is launched. */
public final class DungeonRegressionTest {
    private static int assertions;
    private static void require(boolean value, String message) { assertions++; if (!value) throw new AssertionError(message); }
    public static void run() throws Exception {
        DungeonTerrainRegressionTest.run();
        DungeonBoundaryTest.run();
        for (var state : DungeonLifecycle.values()) {
            require(state.mayEnter(DungeonLifecycle.ABORTED), "all phases safely abortable");
            if (state == DungeonLifecycle.ABORTED || state == DungeonLifecycle.EXTRACTING)
                require(!state.mayEnter(DungeonLifecycle.RUNNING), "terminal phase cannot restart combat");
        }
        require(!DungeonLifecycle.ENTERING.mayEnter(DungeonLifecycle.EXTRACTING), "no reward before roster entry completes");
        require(!DungeonLifecycle.PREPARING.mayEnter(DungeonLifecycle.RUNNING), "no skipping ready/payment phase");
        CompoundTag phase = new CompoundTag();
        for (var next : List.of(DungeonLifecycle.READY, DungeonLifecycle.ENTERING, DungeonLifecycle.RUNNING, DungeonLifecycle.BOSS, DungeonLifecycle.EXTRACTING))
            DungeonSessionData.transition(phase, next);
        try { DungeonSessionData.transition(phase, DungeonLifecycle.RUNNING); throw new AssertionError("terminal reopen"); }
        catch (IllegalStateException expected) { require(phase.getStringOr("state", "").equals("EXTRACTING"), "production transition rejects terminal reopening without mutation"); }
        var buffer = io.netty.buffer.Unpooled.buffer();
        try {
            var request = new com.yichede.yichederrpg.network.packet.dungeon.RequestEnterDungeonPacket("rift", 500, "nightmare");
            var codec = com.yichede.yichederrpg.network.packet.dungeon.RequestEnterDungeonPacket.STREAM_CODEC;
            codec.encode(buffer, request); require(codec.decode(buffer).equals(request), "challenge/difficulty network roundtrip");
            buffer.clear();
            var timer = new com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonTimerPacket(true, "rift", 90, 1800, "擊敗守護者");
            var timerCodec = com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonTimerPacket.STREAM_CODEC;
            timerCodec.encode(buffer, timer); require(timerCodec.decode(buffer).equals(timer), "objective/timer network roundtrip");
        } finally { buffer.release(); }
        for (int size : new int[]{1, 2, 4, 32, 128}) {
            List<Integer> members = java.util.stream.IntStream.range(0, size).boxed().toList();
            for (int missing = 0; missing < size; missing++) {
                int absent = missing; int[] tickets = new int[size]; Arrays.fill(tickets, 1); tickets[missing] = 0;
                boolean result = DungeonTicketTransaction.charge(members, n -> tickets[n] > 0, n -> tickets[n]--, n -> tickets[n]++);
                require(!result, "missing member cancels entire roster");
                for (int i = 0; i < size; i++) require(tickets[i] == (i == absent ? 0 : 1), "no partial debit");
            }
            int[] tickets = new int[size]; Arrays.fill(tickets, 2);
            require(DungeonTicketTransaction.charge(members, n -> tickets[n] > 0, n -> tickets[n]--, n -> tickets[n]++), "all ready");
            for (int count : tickets) require(count == 1, "exactly one ticket per member");
        }
        List<Integer> debited = new ArrayList<>();
        try {
            DungeonTicketTransaction.charge(List.of(1, 2, 3), n -> true, n -> { if (n == 3) throw new IllegalStateException("fault"); debited.add(n); }, debited::remove);
            throw new AssertionError("fault must propagate");
        } catch (IllegalStateException expected) { require(debited.isEmpty(), "fault rolls back successful earlier debits"); }
        require(!DungeonTicketTransaction.charge(List.of(), n -> true, n -> {}, n -> {}), "empty roster rejected");
        for (int level = 1; level <= 500; level++) for (int difficulty = 0; difficulty < 3; difficulty++) {
            require(DungeonRules.challenge(level, 500, 1) == level, "explicit lower challenge retained");
            require(DungeonRules.rewardBottles(level, difficulty) >= 6 && DungeonRules.rewardBottles(level, difficulty) <= 64, "reward cap");
            for (int members = 1; members <= 128; members++) {
                double hp = DungeonRules.healthScale(members, difficulty);
                require(Double.isFinite(hp) && hp >= 1, "finite party hp");
                require(hp >= DungeonRules.healthScale(Math.max(1, members - 1), difficulty), "monotonic party hp");
            }
            require(DungeonRules.damageScale(difficulty) <= 1.2, "damage not multiplied by party size");
        }
        require(DungeonRules.rankForLevel(19) == 0 && DungeonRules.rankForLevel(20) == 1 && DungeonRules.rankForLevel(500) == 6, "life rank gates");
        var provider = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        UUID owner = UUID.randomUUID(), instance = UUID.randomUUID();
        DungeonLootSavedData loot = new DungeonLootSavedData();
        List<ItemStack> full = new ArrayList<>();
        for (int i = 0; i < 540; i++) full.add(new ItemStack(Items.STONE, 64));
        loot.replaceLoot(owner, full); require(loot.isFull(owner), "admission detects full inbox");
        require(loot.grantOnce(owner, instance + "/boss", List.of(new ItemStack(Items.DIAMOND, 3)), 100), "first award");
        require(loot.getLoot(owner).size() == 541 && loot.getTotalPages(owner) == 11, "overflow is visible and claimable");
        require(!loot.grantOnce(owner, instance + "/boss", List.of(new ItemStack(Items.DIAMOND, 3)), 100), "duplicate award rejected");
        CompoundTag saved = loot.save(new CompoundTag(), provider);
        var reloaded = DungeonLootSavedData.load(saved, provider);
        require(reloaded.getLoot(owner).size() == 541, "overflow survives codec roundtrip");
        require(!reloaded.grantOnce(owner, instance + "/boss", List.of(new ItemStack(Items.DIAMOND, 3))), "receipt survives reload");
        UUID other = UUID.randomUUID();
        reloaded.addLoot(other, new ItemStack(Items.GOLD_INGOT, 10));
        List<ItemStack> snapshot = reloaded.getLoot(other);
        reloaded.addLoot(other, new ItemStack(Items.GOLD_INGOT, 3));
        reloaded.addLoot(other, new ItemStack(Items.DIAMOND, 2));
        reloaded.withdrawPage(other, snapshot, List.of(new ItemStack(Items.GOLD_INGOT, 6)));
        require(reloaded.getLoot(other).stream().filter(s -> s.is(Items.GOLD_INGOT)).mapToInt(ItemStack::getCount).sum() == 9, "withdraw delta keeps newly merged loot");
        require(reloaded.getLoot(other).stream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum() == 2, "withdraw delta keeps appended loot");
        DungeonSessionData journal = new DungeonSessionData();
        journal.create(instance, owner, List.of(owner, other), "plains", 100, "hard");
        DungeonSessionData.add(journal.session(instance), "paid", owner.toString());
        DungeonSessionData.add(journal.session(instance), "arrived", other.toString());
        journal.session(instance).putInt("objectives", 2);
        var restored = DungeonSessionData.load(journal.save(new CompoundTag(), provider), provider);
        require(restored.instance(owner).equals(instance) && restored.members(instance).size() == 2, "roster/owner roundtrip");
        require(DungeonSessionData.has(restored.session(instance), "paid", owner.toString()), "payer journal roundtrip");
        require(restored.session(instance).getIntOr("objectives", 0) == 2 && restored.difficulty(instance) == DungeonDifficulty.HARD, "objective/difficulty roundtrip");
        restored.close(instance); require(restored.instance(owner) == null, "closure releases member locks");
        DungeonSavedData registry = new DungeonSavedData();
        List<DungeonSavedData.InstanceInfo> records = new ArrayList<>();
        for (int i = -50; i < 50; i++) {
            var info = new DungeonSavedData.InstanceInfo(UUID.randomUUID(), "plains", "test:world", 1, i * 4096, -i * 4096, 100, 0, false, false);
            records.add(info); registry.addInstance(info);
        }
        for (var info : records) {
            for (int offset = -1152; offset <= 1152; offset += 128)
                require(registry.nearby("test:world", (int) info.centerX() + offset, (int) info.centerZ()).contains(info), "spatial index includes edge/negative cells");
            require(registry.nearby("test:other", (int) info.centerX(), (int) info.centerZ()).isEmpty(), "dimension isolation");
        }
        var first = records.getFirst(); registry.removeInstance(first.uuid());
        require(!registry.nearby(first.levelKey(), (int) first.centerX(), (int) first.centerZ()).contains(first), "index removal");
        try { registry.getInstances().clear(); throw new AssertionError("mutable registry"); } catch (UnsupportedOperationException expected) { assertions++; }
        String root = "src/main/java/com/yichede/yichederrpg/";
        String manager = Files.readString(Path.of(root + "dungeon/DungeonManager.java"));
        String packet = Files.readString(Path.of(root + "network/packet/dungeon/RequestEnterDungeonPacket.java"));
        require(manager.contains("DungeonTicketTransaction.charge") && manager.contains("DungeonAdmission.check"), "production transaction wiring");
        String api = Files.readString(Path.of(root + "dungeon/DungeonAPI.java"));
        require(packet.contains("DungeonAPI.get().requestEntry(player, payload.dungeonId, payload.challengeLevel, payload.difficulty)")
                && !packet.contains("DungeonManager."), "packet uses the admission boundary");
        require(api.contains("if (invalidChallenge(challengeLevel, difficulty)) return;")
                && api.contains("challengeLevel > 500") && api.contains("noneMatch"), "server rejects invalid challenge/difficulty");
        require(!manager.contains("name.startsWith(\"dungeon_\")"), "cleanup is an exact dimension allowlist");
        require(Files.readString(Path.of(root + "dungeon/DungeonCompletionReward.java")).contains("grantOnce"), "completion durable receipt wiring");
        System.out.println("Dungeon regression assertions: " + assertions);
    }
}
