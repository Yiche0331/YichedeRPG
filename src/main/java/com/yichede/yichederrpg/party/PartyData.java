package com.yichede.yichederrpg.party;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public record PartyData(
        UUID id,
        UUID leader,
        Set<UUID> members,
        Set<UUID> invites,
        boolean allowFriendlyFire,
        int xpShareRange
) {

    public PartyData {
        members = Set.copyOf(members);
        invites = Set.copyOf(invites);
    }

    public static final MapCodec<PartyData> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.fieldOf("id").forGetter(p -> p.id.toString()),
                    Codec.STRING.fieldOf("leader").forGetter(p -> p.leader.toString()),
                    Codec.STRING.listOf().fieldOf("members").forGetter(p -> p.members.stream().map(UUID::toString).toList()),
                    Codec.STRING.listOf().fieldOf("invites").forGetter(p -> p.invites.stream().map(UUID::toString).toList()),
                    Codec.BOOL.fieldOf("allowFriendlyFire").forGetter(PartyData::allowFriendlyFire),
                    Codec.INT.fieldOf("xpShareRange").forGetter(PartyData::xpShareRange)
            ).apply(instance, (idStr, leaderStr, membersStr, invitesStr, friendly, range) ->
                    new PartyData(
                            UUID.fromString(idStr),
                            UUID.fromString(leaderStr),
                            new HashSet<>(membersStr.stream().map(UUID::fromString).toList()),
                            new HashSet<>(invitesStr.stream().map(UUID::fromString).toList()),
                            friendly,
                            range
                    ))
    );

    public static PartyData create(UUID leader, int xpShareRange) {
        UUID id = UUID.randomUUID();
        Set<UUID> members = new HashSet<>();
        members.add(leader);
        return new PartyData(id, leader, members, new HashSet<>(), false, xpShareRange);
    }

    public boolean isMember(UUID player) {
        return members.contains(player);
    }

    public boolean isLeader(UUID player) {
        return leader.equals(player);
    }

    public boolean canJoin(int maxSize) {
        return members.size() < maxSize;
    }
}




