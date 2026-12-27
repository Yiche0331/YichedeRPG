package com.yichede.yichederrpg.party;

import com.yichede.yichederrpg.config.RPGConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class PartyAPI {

    /** Server-thread snapshot. No pending invites or mutable storage escape the party module. */
    public record Roster(UUID leader, Set<UUID> members) {
        public Roster {
            members = Set.copyOf(members);
        }

        public boolean isLeader(UUID member) {
            return leader.equals(member);
        }
    }

    public static Optional<Roster> rosterOf(MinecraftServer server, UUID member) {
        return PartyService.data(server).getPartyByMember(member)
                .map(party -> new Roster(party.leader(), party.members()));
    }

    /** Membership is authoritative even if the owner is offline. Two solo players never match. */
    public static boolean sameParty(MinecraftServer server, UUID owner, UUID actor) {
        return PartyService.data(server).getPartyByMember(owner)
                .map(party -> party.isMember(actor)).orElse(false);
    }

    public static int xpShareRange(MinecraftServer server, UUID partyId) {
        return PartyService.get(server, partyId).map(PartyData::xpShareRange)
                .orElse(RPGConfig.INSTANCE.partyXpShareRange.get());
    }

    public Optional<UUID> getPartyId(ServerPlayer player) {
        PartyMembership mem = PartyService.reconcile(player);
        return Optional.ofNullable(mem.getPartyId());
    }
}




