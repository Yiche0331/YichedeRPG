package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.party.PartyData;
import com.yichede.yichederrpg.party.PartySavedData;
import com.yichede.yichederrpg.party.client.PartyClientData;
import com.yichede.yichederrpg.network.packet.party.SyncPartyMembershipPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Executes production ledger, codec, recovery planner, packet codec and mining gate. No client/world is launched. */
public final class PartyWarshipIntegrityRegressionTest {
    private PartyWarshipIntegrityRegressionTest() {}
    public static void run() {
        UUID alice = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID bob = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID carol = UUID.fromString("00000000-0000-0000-0000-000000000003");
        var saved = new PartySavedData(32);
        var first = saved.createParty(alice);
        var second = saved.createParty(bob);
        expectFailure(() -> saved.createParty(alice), "duplicate create rejected");
        expectFailure(() -> saved.update(new PartyData(second.id(), bob, Set.of(alice, bob), Set.of(), false, 32)),
                "cross-party membership update rejected before mutation");
        require(saved.getAll().size() == 2 && saved.getPartyByMember(alice).orElseThrow().id().equals(first.id()), "failed update leaves both parties intact");
        expectFailure(() -> first.members().add(carol), "party members immutable");
        saved.update(new PartyData(first.id(), alice, Set.of(alice, carol), Set.of(), false, 32));
        require(saved.getPartyByMember(carol).orElseThrow().id().equals(first.id()), "added member indexed");
        saved.update(first);
        require(saved.getPartyByMember(carol).isEmpty(), "removed member index released");
        saved.disband(first.id());
        require(saved.getPartyByMember(alice).isEmpty(), "disband removes membership index");

        // Legacy duplicate rows load deterministically regardless of file/list/HashMap order.
        var legacy1 = new PartyData(new UUID(0, 10), alice, Set.of(alice, carol), Set.of(), false, 32);
        var legacy2 = new PartyData(new UUID(0, 20), carol, Set.of(bob, carol), Set.of(), false, 32);
        var migrated = PartySavedData.load(partyTag(List.of(legacy2, legacy1)), 32);
        var reordered = PartySavedData.load(partyTag(List.of(legacy1, legacy2)), 32);
        require(migrated.getPartyByMember(carol).orElseThrow().id().equals(legacy1.id()), "one deterministic owner after legacy migration");
        require(migrated.getParty(legacy2.id()).orElseThrow().leader().equals(bob), "duplicate leader replaced by remaining member");
        require(migrated.getPartyByMember(carol).equals(reordered.getPartyByMember(carol)), "migration independent of order");

        var queue = new PartySavedData(32);
        require(queue.beginMatch(alice, 100) && !queue.beginMatch(alice, 101), "duplicate queue admission rejected");
        require(queue.cancelMatch(alice) && !queue.cancelMatch(alice) && queue.pendingRefund(alice) == 9, "cancel accrues refund once");
        queue = PartySavedData.load(queue.save(new CompoundTag(), null), 32);
        require(queue.pendingRefund(alice) == 9 && !queue.isMatching(alice), "offline refund survives actual NBT save/load");
        require(queue.deliverRefund(alice, offered -> 0) == 0 && queue.pendingRefund(alice) == 9, "full inventory retains refund");
        require(queue.deliverRefund(alice, offered -> 4) == 4 && queue.pendingRefund(alice) == 5, "partial inventory delivery retains exact remainder");
        var retry = queue;
        expectFailure(() -> retry.deliverRefund(alice, offered -> { throw new IllegalStateException("fixture"); }), "failed delivery remains retryable");
        require(queue.pendingRefund(alice) == 5, "delivery failure preserves balance");
        require(queue.deliverRefund(alice, offered -> offered) == 5, "remaining refund delivered exactly");
        require(queue.deliverRefund(alice, offered -> { throw new AssertionError("duplicate refund delivery"); }) == 0, "completed refund never replays");
        require(queue.beginMatch(alice, 1000) && queue.beginMatch(bob, 1001), "two candidates admitted");
        queue = PartySavedData.load(queue.save(new CompoundTag(), null), 32);
        require(queue.isMatching(alice) && queue.isMatching(bob), "paid queue survives restart");
        require(queue.completeMatch(alice, bob, 1).isEmpty() && queue.isMatching(alice), "configuration capacity checked before queue consumption");
        var matched = queue.completeMatch(alice, bob, 2).orElseThrow();
        require(matched.members().equals(Set.of(alice, bob)) && !queue.isMatching(alice) && !queue.isMatching(bob), "match commits memberships and consumes both queue entries");
        require(!queue.beginMatch(alice, 1002) && !queue.cancelMatch(alice) && queue.pendingRefund(alice) == 0, "successful or already-partied match cannot refund or requeue");
        require(queue.completeMatch(alice, bob, 2).isEmpty(), "match completion idempotent");
        require(queue.beginMatch(carol, 2000), "third member queued");
        queue.update(new PartyData(matched.id(), matched.leader(), Set.of(alice, bob, carol), Set.of(), false, 32));
        require(queue.completeMatch(alice, carol, 4).isEmpty(), "membership changed while queued rejects match");
        queue = PartySavedData.load(queue.save(new CompoundTag(), null), 32);
        require(!queue.isMatching(carol) && queue.pendingRefund(carol) == 9, "legacy queued party member safely settled during load");

        var packet = new SyncPartyMembershipPacket(Optional.empty(), Set.of(new UUID(0, 42)), true, 17, 9);
        var buffer = Unpooled.buffer();
        try {
            SyncPartyMembershipPacket.STREAM_CODEC.encode(buffer, packet);
            require(SyncPartyMembershipPacket.STREAM_CODEC.decode(buffer).equals(packet), "matching/refund packet round trip");
        } finally { buffer.release(); }
        PartyClientData.update(null, packet.pendingInvites(), true, 17, 9);
        require(PartyClientData.isMatching() && PartyClientData.pendingRefund() == 9 && PartyClientData.elapsedSeconds() == 17,
                "queue is synchronized client state, independent of individual screen instances");
        PartyClientData.clear();
        require(!PartyClientData.isMatching() && PartyClientData.pendingRefund() == 0, "disconnect clears client queue projection");

        var chest = Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
                .setValue(BlockStateProperties.WATERLOGGED, true);
        var inventory = new CompoundTag(); inventory.putString("fixture", "inventory preserved");
        var block = new ShipBlockData(new BlockPos(-4, 3, 2), chest, inventory);
        var encoded = WarshipStateStorage.encode(List.of(block));
        var stateTag = encoded.getFirst().getCompoundOrEmpty("BlockState");
        require(stateTag.getStringOr("id", "").equals("minecraft:chest"), "disk state stores namespaced block name");
        var stone = new ShipBlockData(BlockPos.ZERO, Blocks.STONE.defaultBlockState(), null);
        var plain = WarshipStateStorage.decode(WarshipStateStorage.encode(List.of(stone)));
        require(!plain.needsRecovery() && plain.blocks().getFirst().state().is(Blocks.STONE), "default state remains a readable compound");
        var previous = encoded.getFirst().copy();
        var previousState = new CompoundTag();
        previousState.putString("Name", "minecraft:chest");
        previousState.put("Properties", stateTag.getCompoundOrEmpty("properties").copy());
        previous.put("BlockState", previousState);
        var migratedShip = WarshipStateStorage.decode(List.of(previous));
        require(!migratedShip.needsRecovery() && migratedShip.blocks().getFirst().state().equals(chest)
                && inventory.equals(migratedShip.blocks().getFirst().blockEntityTag())
                && !previousState.contains("id"), "26.2 named state preserves orientation and inventory without rewriting input");
        var decoded = WarshipStateStorage.decode(encoded);
        require(!decoded.needsRecovery() && decoded.blocks().getFirst().state().equals(chest)
                && decoded.blocks().getFirst().blockEntityTag().equals(inventory), "block properties and inventory NBT survive stable codec");
        var withWrongRuntimeId = encoded.getFirst().copy(); withWrongRuntimeId.putInt("State", Integer.MAX_VALUE);
        require(WarshipStateStorage.decode(List.of(withWrongRuntimeId)).blocks().getFirst().state().equals(chest), "runtime ID has no influence on namespaced storage");
        var legacy = new CompoundTag(); legacy.putLong("Pos", block.localPos().asLong()); legacy.putInt("State", 1);
        legacy.put("BlockEntity", inventory.copy());
        var old = WarshipStateStorage.decode(List.of(legacy));
        require(old.needsRecovery() && old.blocks().getFirst().state().isAir(), "legacy numeric ID never guessed using new registry");
        require(old.recoveryCopy().getFirst().equals(legacy), "unresolved legacy bytes preserved");
        var missing = encoded.getFirst().copy(); missing.getCompoundOrEmpty("BlockState").putString("id", "missing_mod:machine");
        require(WarshipStateStorage.decode(List.of(missing)).needsRecovery(), "missing block mod retained for recovery");
        var verified = WarshipStateStorage.recover(old.blocks(), pos -> block, b -> b.state().is(Blocks.CHEST), b -> true);
        require(verified.isPresent() && verified.get().getFirst().blockEntityTag().equals(inventory), "actual recovery planner reads authoritative block with inventory");
        require(WarshipStateStorage.recover(old.blocks(), pos -> block, b -> true, b -> false).isEmpty(), "foreign core rejects complete recovery");
        require(WarshipStateStorage.recover(old.blocks(), pos -> null, b -> true, b -> true).isEmpty(), "missing shadow retains unresolved data");
        require(WarshipStateStorage.recover(List.of(block, block), pos -> block, b -> true, b -> true).isEmpty(), "duplicate positions fail closed");

        var gate = new WarshipMiningTickGate();
        for (long tick = 0; tick < 500; tick++) {
            require(gate.accept(alice, tick), "one mining step allowed per server tick");
            for (int duplicate = 0; duplicate < 32; duplicate++) require(!gate.accept(alice, tick), "packet bursts cannot multiply mining progress");
            require(gate.accept(bob, tick), "other player's legitimate mining independent");
        }
        gate.forget(alice); require(gate.accept(alice, 499), "logout removes old mining gate");
        gate.clear(); require(gate.accept(bob, 0), "new server session starts cleanly");
        System.out.println("PASS: party unique membership/migration, durable matching/refunds, matching packet, warship named-state/recovery planner and per-tick mining gate. Offline only.");
    }

    private static CompoundTag partyTag(List<PartyData> parties) {
        var tag = new CompoundTag(); var rows = new ListTag();
        for (PartyData party : parties) rows.add(PartyData.CODEC.codec().encodeStart(NbtOps.INSTANCE, party).getOrThrow());
        tag.put("parties", rows); tag.putInt("defaultRange", 32); return tag;
    }
    private static void expectFailure(Runnable operation, String message) {
        boolean failed = false;
        try { operation.run(); } catch (RuntimeException expected) { failed = true; }
        require(failed, message);
    }
}
