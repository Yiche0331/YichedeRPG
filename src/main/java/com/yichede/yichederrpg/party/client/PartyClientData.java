package com.yichede.yichederrpg.party.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class PartyClientData {
    private static UUID partyId = null;
    private static final Set<UUID> pendingInvites = new HashSet<>();
    private static final List<MemberInfo> members = new ArrayList<>();
    private static boolean matching;
    private static int elapsedSeconds;
    private static int refund;
    private static long revision;

    public static void update(UUID id, Set<UUID> invites, boolean queued, int elapsed, int pendingRefund) {
        partyId = id;
        pendingInvites.clear();
        pendingInvites.addAll(invites);
        matching = queued;
        elapsedSeconds = Math.clamp(elapsed, 0, 60);
        refund = Math.max(0, pendingRefund);
        revision++;
        if (partyId == null) {
            members.clear();
        }
    }

    public static boolean isMatching() { return matching; }
    public static int elapsedSeconds() { return elapsedSeconds; }
    public static int pendingRefund() { return refund; }
    public static long revision() { return revision; }
    public static void clear() { update(null, Set.of(), false, 0, 0); members.clear(); }

    public static void updateMembers(List<MemberInfo> newMembers) {
        members.clear();
        members.addAll(newMembers);
    }

    public static UUID getPartyId() {
        return partyId;
    }

    public static Set<UUID> getPendingInvites() {
        return Set.copyOf(pendingInvites);
    }

    public static List<MemberInfo> getMembers() {
        return List.copyOf(members);
    }

    public static boolean isInParty() {
        return partyId != null;
    }

    public record MemberInfo(UUID uuid, String name, float hp, float maxHp, String dimension, int x, int y, int z, int level) {}
}
