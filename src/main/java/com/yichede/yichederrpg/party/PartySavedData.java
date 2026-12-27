package com.yichede.yichederrpg.party;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class PartySavedData extends SavedData {

    private static final String NAME = YiCheDeRPG.MOD_ID + "_parties";
    private static final int DEFAULT_RANGE_FALLBACK = 32;

    public static final Codec<PartySavedData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    PartyData.CODEC.codec().listOf().fieldOf("parties").forGetter(data -> data.parties.values().stream().toList()),
                    Codec.INT.fieldOf("defaultRange").orElse(DEFAULT_RANGE_FALLBACK).forGetter(data -> data.xpShareDefault)
            ).apply(instance, (parties, range) -> {
                PartySavedData data = new PartySavedData(range);
                parties.forEach(p -> data.parties.put(p.id(), p));
                data.repairMembershipIndex();
                return data;
            })
    );

    public static SavedDataType<PartySavedData> type(int defaultRange) {
        return RpgSavedDataBridge.type(NAME, () -> new PartySavedData(defaultRange),
                (tag, provider) -> load(tag, defaultRange), PartySavedData::save);
    }

    private final Map<UUID, PartyData> parties = new HashMap<>();
    private final Map<UUID, UUID> membershipIndex = new HashMap<>();
    private final Map<UUID, Long> matching = new HashMap<>();
    private final Map<UUID, Integer> refunds = new HashMap<>();
    private final int xpShareDefault;

    public PartySavedData(int xpShareDefault) {
        this.xpShareDefault = xpShareDefault;
    }

    public static PartySavedData get(MinecraftServer server, int xpShareDefault) {
        return RpgSavedDataBridge.overworld(server, type(xpShareDefault));
    }

    public static PartySavedData load(CompoundTag tag, int xpShareDefault) {
        PartySavedData data = CODEC.parse(NbtOps.INSTANCE, tag).result().orElseGet(() -> new PartySavedData(xpShareDefault));
        readAmounts(tag.getCompoundOrEmpty("Matching"), (id, amount) -> data.matching.put(id, amount));
        readAmounts(tag.getCompoundOrEmpty("Refunds"), (id, amount) -> {
            if (amount > 0 && amount <= Integer.MAX_VALUE) data.refunds.put(id, amount.intValue());
        });
        // A saved queue is never silently discarded. Invalid legacy members are settled once.
        for (UUID id : java.util.List.copyOf(data.matching.keySet()))
            if (data.membershipIndex.containsKey(id)) data.cancelMatch(id);
        return data;
    }

    private static void readAmounts(CompoundTag tag, java.util.function.BiConsumer<UUID, Long> sink) {
        for (String key : tag.keySet()) {
            try { sink.accept(UUID.fromString(key), tag.getLongOr(key, 0)); }
            catch (IllegalArgumentException ignored) { /* Ignore malformed unrelated ledger keys. */ }
        }
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CODEC.encodeStart(NbtOps.INSTANCE, this)
                .result()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .ifPresent(tag::merge);
        CompoundTag matches = new CompoundTag();
        matching.forEach((id, value) -> matches.putLong(id.toString(), value));
        tag.put("Matching", matches);
        CompoundTag pending = new CompoundTag();
        refunds.forEach((id, value) -> pending.putLong(id.toString(), value));
        tag.put("Refunds", pending);
        tag.putInt("PartySchema", 2);
        return tag;
    }

    public PartyData createParty(UUID leader) {
        if (membershipIndex.containsKey(leader)) throw new IllegalStateException("Player already belongs to a party");
        PartyData party = PartyData.create(leader, xpShareDefault);
        update(party);
        return party;
    }

    public void disband(UUID partyId) {
        PartyData removed = parties.remove(partyId);
        if (removed != null) removed.members().forEach(id -> membershipIndex.remove(id, partyId));
        setDirty();
    }

    public Optional<PartyData> getParty(UUID id) {
        return Optional.ofNullable(parties.get(id));
    }

    public Optional<PartyData> getPartyByMember(UUID memberId) {
        return Optional.ofNullable(membershipIndex.get(memberId)).flatMap(this::getParty);
    }

    public Collection<PartyData> getAll() {
        return java.util.List.copyOf(parties.values());
    }

    public void update(PartyData data) {
        if (data.members().isEmpty()) { disband(data.id()); return; }
        if (!data.members().contains(data.leader())) throw new IllegalArgumentException("Party leader must be a member");
        for (UUID id : data.members()) {
            UUID existing = membershipIndex.get(id);
            if (existing != null && !existing.equals(data.id())) throw new IllegalStateException("Player already belongs to another party");
        }
        PartyData previous = parties.get(data.id());
        if (previous != null) previous.members().forEach(id -> membershipIndex.remove(id, data.id()));
        parties.put(data.id(), data);
        data.members().forEach(id -> membershipIndex.put(id, data.id()));
        setDirty();
    }

    /** Deterministic migration: one UUID owns one membership; never depends on HashMap iteration. */
    private void repairMembershipIndex() {
        membershipIndex.clear();
        boolean repaired = false;
        var ordered = parties.values().stream().sorted(java.util.Comparator.comparing(p -> p.id().toString())).toList();
        parties.clear();
        for (PartyData party : ordered) {
            var members = new java.util.HashSet<>(party.members());
            members.removeAll(membershipIndex.keySet());
            if (members.isEmpty()) { repaired = true; continue; }
            UUID leader = members.contains(party.leader()) ? party.leader()
                    : members.stream().min(java.util.Comparator.comparing(UUID::toString)).orElseThrow();
            PartyData fixed = new PartyData(party.id(), leader, members, party.invites(), party.allowFriendlyFire(), party.xpShareRange());
            repaired |= !fixed.equals(party);
            parties.put(fixed.id(), fixed);
            members.forEach(id -> membershipIndex.put(id, fixed.id()));
        }
        if (repaired) {
            setDirty();
            YiCheDeRPG.LOGGER.warn("Repaired duplicate/invalid party memberships deterministically; player attachments will reconcile on login");
        }
    }

    public boolean beginMatch(UUID id, long now) {
        if (membershipIndex.containsKey(id) || matching.containsKey(id)) return false;
        matching.put(id, now); setDirty(); return true;
    }
    public boolean isMatching(UUID id) { return matching.containsKey(id); }
    public Map<UUID, Long> matchingSnapshot() { return Map.copyOf(matching); }
    public long matchStartedAt(UUID id) { return matching.getOrDefault(id, 0L); }
    public int pendingRefund(UUID id) { return refunds.getOrDefault(id, 0); }
    /** Queue removal and refund accrual are one persisted transition; repeated cancellation is a no-op. */
    public boolean cancelMatch(UUID id) {
        if (matching.remove(id) == null) return false;
        refunds.merge(id, 9, Math::addExact); setDirty(); return true;
    }
    public Optional<PartyData> completeMatch(UUID first, UUID second, int maxMembers) {
        if (first.equals(second) || maxMembers < 2 || !matching.containsKey(first) || !matching.containsKey(second)
                || membershipIndex.containsKey(first) || membershipIndex.containsKey(second)) return Optional.empty();
        PartyData party = PartyData.create(first, xpShareDefault);
        party = new PartyData(party.id(), first, java.util.Set.of(first, second), java.util.Set.of(), false, xpShareDefault);
        update(party);
        matching.remove(first); matching.remove(second); setDirty();
        return Optional.of(party);
    }
    /** Delivery acknowledges only accepted items. Full inventory keeps the balance for a later retry. */
    public int deliverRefund(UUID id, java.util.function.IntUnaryOperator deliver) {
        int pending = pendingRefund(id);
        if (pending == 0) return 0;
        int offered = Math.min(64, pending);
        int accepted = deliver.applyAsInt(offered);
        if (accepted < 0 || accepted > offered) throw new IllegalArgumentException("Invalid refund acknowledgement");
        if (accepted > 0) {
            if (accepted == pending) refunds.remove(id); else refunds.put(id, pending - accepted);
            setDirty();
        }
        return accepted;
    }
}
