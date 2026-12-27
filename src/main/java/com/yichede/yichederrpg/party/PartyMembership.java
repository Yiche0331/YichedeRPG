package com.yichede.yichederrpg.party;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class PartyMembership {

    public static final MapCodec<PartyMembership> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.optionalFieldOf("partyId").forGetter(m -> m.partyId == null ? Optional.empty() : Optional.of(m.partyId.toString())),
                    Codec.STRING.listOf().fieldOf("pendingInvites").forGetter(m -> m.pendingInvites.stream().map(UUID::toString).toList())
            ).apply(instance, (partyIdStr, invitesStr) -> {
                PartyMembership data = new PartyMembership();
                partyIdStr.ifPresent(id -> data.partyId = safeUUID(id));
                invitesStr.forEach(id -> {
                    UUID u = safeUUID(id);
                    if (u != null) data.pendingInvites.add(u);
                });
                return data;
            })
    );

    private UUID partyId;
    private final Set<UUID> pendingInvites = new HashSet<>();

    public UUID getPartyId() {
        return partyId;
    }

    public void setPartyId(UUID partyId) {
        this.partyId = partyId;
    }

    public Set<UUID> getPendingInvites() {
        return pendingInvites;
    }

    public void clearInvites() {
        pendingInvites.clear();
    }

    public void addInvite(UUID partyId) {
        pendingInvites.add(partyId);
    }

    public void removeInvite(UUID partyId) {
        pendingInvites.remove(partyId);
    }

    public boolean hasParty() {
        return partyId != null;
    }

    public void leaveParty() {
        this.partyId = null;
    }

    private static UUID safeUUID(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (Exception e) {
            return null;
        }
    }
}

