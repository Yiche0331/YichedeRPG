package com.yichede.yichederrpg.party;

import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.party.SyncPartyMembershipPacket;
import com.yichede.yichederrpg.network.packet.party.SyncPartyMembersPacket;
import com.yichede.yichederrpg.party.client.PartyClientData;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@SuppressWarnings("resource")
public final class PartyService {

    private static final Map<UUID, Integer> LAST_SYNC_FINGERPRINTS = new HashMap<>();

    private PartyService() {}

    public static PartySavedData data(MinecraftServer server) {
        int range = RPGConfig.INSTANCE.partyXpShareRange.get();
        return PartySavedData.get(server, range);
    }

    public static Optional<PartyData> get(MinecraftServer server, UUID id) {
        return data(server).getParty(id);
    }

    public static void sync(ServerPlayer player) {
        PartyMembership membership = reconcile(player);
        PartySavedData saved = data(player.level().getServer());
        RpgNetworkBridge.sendToPlayer(player, new SyncPartyMembershipPacket(
                Optional.ofNullable(membership.getPartyId()),
                membership.getPendingInvites(), saved.isMatching(player.getUUID()),
                Math.max(0, (int) Math.min(60, (System.currentTimeMillis() - saved.matchStartedAt(player.getUUID())) / 1000)),
                saved.pendingRefund(player.getUUID())
        ));
        syncMembers(player, membership.getPartyId());
        LAST_SYNC_FINGERPRINTS.put(player.getUUID(), syncFingerprint(player, membership));
    }

    public static void syncIfChanged(ServerPlayer player) {
        PartyMembership membership = reconcile(player);
        int fingerprint = syncFingerprint(player, membership);
        if (!Objects.equals(LAST_SYNC_FINGERPRINTS.get(player.getUUID()), fingerprint)) {
            sync(player);
        }
    }

    public static void clearSyncCache(ServerPlayer player) {
        if (player != null) {
            LAST_SYNC_FINGERPRINTS.remove(player.getUUID());
        }
    }

    public static void clearSession() { LAST_SYNC_FINGERPRINTS.clear(); }

    /** SavedData is authoritative; attachment is only the player's synchronized projection. */
    public static PartyMembership reconcile(ServerPlayer player) {
        PartyMembership membership = RpgPlayerBridge.partyMembership(player);
        PartySavedData saved = data(player.level().getServer());
        UUID actual = saved.getPartyByMember(player.getUUID()).map(PartyData::id).orElse(null);
        membership.setPartyId(actual);
        membership.getPendingInvites().removeIf(id -> saved.getParty(id)
                .map(p -> !p.invites().contains(player.getUUID())).orElse(true));
        return membership;
    }

    private static int syncFingerprint(ServerPlayer player, PartyMembership membership) {
        PartySavedData saved = data(player.level().getServer());
        int result = Objects.hash(membership.getPartyId(), membership.getPendingInvites(),
                saved.isMatching(player.getUUID()), saved.pendingRefund(player.getUUID()));
        if (saved.isMatching(player.getUUID())) result = 31 * result + (int) (System.currentTimeMillis() / 1000);
        UUID partyId = membership.getPartyId();
        MinecraftServer server = player.level().getServer();
        if (partyId == null || server == null) {
            return result;
        }
        PartyData party = data(server).getParty(partyId).orElse(null);
        if (party == null) {
            return result;
        }
        for (UUID memberId : party.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            result = 31 * result + memberId.hashCode();
            if (member != null) {
                result = 31 * result + Float.floatToIntBits(member.getHealth());
                result = 31 * result + Float.floatToIntBits(member.getMaxHealth());
                result = 31 * result + member.level().dimension().hashCode();
                result = 31 * result + member.getBlockX();
                result = 31 * result + member.getBlockY();
                result = 31 * result + member.getBlockZ();
                result = 31 * result + member.experienceLevel;
            }
        }
        return result;
    }

    private static void syncMembers(ServerPlayer player, UUID partyId) {
        if (partyId == null) {
            RpgNetworkBridge.sendToPlayer(player, new SyncPartyMembersPacket(List.of()));
            return;
        }
        
        MinecraftServer server = player.level().getServer();
        // ServerPlayer.getServer() is available in 1.21.10 mappings
        
        PartySavedData saved = data(server);
        saved.getParty(partyId).ifPresent(party -> {
            List<PartyClientData.MemberInfo> infoList = new ArrayList<>();
            for (UUID memberId : party.members()) {
                ServerPlayer member = server.getPlayerList().getPlayer(memberId);
                if (member != null) {
                    infoList.add(new PartyClientData.MemberInfo(
                            memberId, 
                            member.getName().getString(),
                            member.getHealth(),
                            member.getMaxHealth(),
                            member.level().dimension().identifier().toString(),
                            member.getBlockX(),
                            member.getBlockY(),
                            member.getBlockZ(),
                            member.experienceLevel
                    ));
                }
            }
            RpgNetworkBridge.sendToPlayer(player, new SyncPartyMembersPacket(infoList));
        });
    }

    public static void create(ServerPlayer leader) {
        if (reconcile(leader).hasParty()) {
            sendError(leader, "message.yichederrpg.party_already_in_party"); sync(leader); return;
        }
        if (data(leader.level().getServer()).isMatching(leader.getUUID())) {
            sendError(leader, "message.yichederrpg.party_already_matching"); sync(leader); return;
        }
        if (!consumeItem(leader, Items.DIAMOND, 1)) {
            sendError(leader, "message.yichederrpg.party_need_diamond");
            return;
        }
        ServerLevel level = (ServerLevel) leader.level();
        PartySavedData saved = data(level.getServer());
        PartyData party = saved.createParty(leader.getUUID());
        saved.update(party);
        setMembership(leader, party.id());
    }

    public static void match(ServerPlayer player) {
        if (reconcile(player).hasParty()) {
            sendError(player, "message.yichederrpg.party_already_in_party"); sync(player); return;
        }
        if (data(player.level().getServer()).isMatching(player.getUUID())) {
            sendError(player, "message.yichederrpg.party_already_matching");
            return;
        }
        if (!consumeItem(player, Items.GOLD_INGOT, 10)) {
            sendError(player, "message.yichederrpg.party_need_gold");
            return;
        }
        
        PartyMatchManager.addPlayer(player);
        // 進入異步匹配，暫不返回隊伍
    }

    public static void invite(ServerPlayer leader, ServerPlayer target) {
        PartyMembership membership = reconcile(leader);
        if (leader == target || reconcile(target).hasParty()) {
            sendError(leader, "message.yichederrpg.party_already_in_party"); return;
        }
        if (membership.getPartyId() == null) {
            sendError(leader, "message.yichederrpg.party_not_in_party_invite");
            return;
        }
        ServerLevel level = (ServerLevel) leader.level();
        PartySavedData saved = data(level.getServer());
        PartyData party = saved.getParty(membership.getPartyId()).orElse(null);
        if (party == null) {
            sendError(leader, "message.yichederrpg.party_not_found");
            membership.leaveParty();
            sync(leader);
            return;
        }
        if (!party.isLeader(leader.getUUID())) {
            sendError(leader, "message.yichederrpg.party_only_leader_invite");
            return;
        }
        if (!party.canJoin(maxMembers())) {
            sendError(leader, "message.yichederrpg.party_full");
            return;
        }
        PartyData updated = new PartyData(
                party.id(),
                party.leader(),
                party.members(),
                mergeSet(party.invites(), target.getUUID()),
                party.allowFriendlyFire(),
                party.xpShareRange()
        );
        saved.update(updated);
        PartyMembership targetMem = RpgPlayerBridge.partyMembership(target);
        targetMem.addInvite(party.id());
        sync(target);
        sync(leader);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.party_invite_sent", target.getDisplayName()), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(target, Component.translatable("message.yichederrpg.party_invite_received", leader.getDisplayName()), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(target, inviteActions(party.id()), false);
    }

    public static void acceptInvite(ServerPlayer player, UUID partyId) {
        PartyMembership membership = reconcile(player);
        if (membership.hasParty()) {
            sendError(player, "message.yichederrpg.party_already_in_party");
            return;
        }
        if (!membership.getPendingInvites().contains(partyId)) {
            sendError(player, "message.yichederrpg.party_invite_expired");
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        PartySavedData saved = data(level.getServer());
        PartyData party = saved.getParty(partyId).orElse(null);
        if (party == null) {
            sendError(player, "message.yichederrpg.party_not_found");
            return;
        }
        if (!party.invites().contains(player.getUUID())) {
            sendError(player, "message.yichederrpg.party_invite_expired"); return;
        }
        if (!party.canJoin(maxMembers())) {
            sendError(player, "message.yichederrpg.party_full");
            return;
        }
        PartyData updated = addMember(saved, party, player.getUUID());
        saved.cancelMatch(player.getUUID());
        PartyMatchManager.deliverRefund(player);
        membership.setPartyId(updated.id());
        membership.clearInvites();
        syncParty(updated, level.getServer());
    }

    public static void declineInvite(ServerPlayer player, UUID partyId) {
        PartyMembership membership = RpgPlayerBridge.partyMembership(player);
        if (!membership.getPendingInvites().contains(partyId)) {
            sendError(player, "message.yichederrpg.party_invite_expired");
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        PartySavedData saved = data(level.getServer());
        saved.getParty(partyId).ifPresent(party -> {
            PartyData updated = new PartyData(
                    party.id(),
                    party.leader(),
                    party.members(),
                    party.invites().stream().filter(id -> !id.equals(player.getUUID())).collect(Collectors.toSet()),
                    party.allowFriendlyFire(),
                    party.xpShareRange()
            );
            saved.update(updated);
            ServerPlayer leader = level.getServer().getPlayerList().getPlayer(party.leader());
            if (leader != null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.party_invite_declined_by", player.getDisplayName()), false);
            }
        });

        membership.removeInvite(partyId);
        sync(player);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.party_invite_declined"), false);
    }

    public static void leave(ServerPlayer player) {
        PartyMembership membership = reconcile(player);
        if (membership.getPartyId() == null) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        MinecraftServer server = level.getServer();
        PartySavedData saved = data(level.getServer());
        saved.getParty(membership.getPartyId()).ifPresent(party -> {
            PartyData updated = removeMember(saved, party, player.getUUID());
            if (updated.members().isEmpty()) {
                saved.disband(party.id());
            } else {
                saved.update(updated);
                syncParty(updated, server);
            }
        });
        membership.leaveParty();
        sync(player);
    }

    private static PartyData addMember(PartySavedData saved, PartyData party, UUID player) {
        var members = mergeSet(party.members(), player);
        var invites = party.invites().stream().filter(id -> !id.equals(player)).collect(Collectors.toSet());
        PartyData updated = new PartyData(
                party.id(),
                party.leader(),
                members,
                invites,
                party.allowFriendlyFire(),
                party.xpShareRange()
        );
        saved.update(updated);
        return updated;
    }

    private static PartyData removeMember(PartySavedData saved, PartyData party, UUID player) {
        var members = party.members().stream().filter(id -> !id.equals(player)).collect(Collectors.toSet());
        UUID newLeader = party.leader();
        if (party.isLeader(player) && !members.isEmpty()) {
            newLeader = members.iterator().next();
        }
        PartyData updated = new PartyData(
                party.id(),
                newLeader,
                members,
                party.invites(),
                party.allowFriendlyFire(),
                party.xpShareRange()
        );
        saved.update(updated);
        return updated;
    }

    private static Set<UUID> mergeSet(Set<UUID> source, UUID add) {
        Set<UUID> set = new HashSet<>(source);
        set.add(add);
        return set;
    }

    private static boolean consumeItem(ServerPlayer player, net.minecraft.world.item.Item item, int count) {
        var inv = player.getInventory();
        int available = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(item)) {
                available += stack.getCount();
            }
        }
        if (available < count) {
            return false;
        }
        int remaining = count;
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(item)) continue;
            int used = Math.min(stack.getCount(), remaining);
            stack.shrink(used);
            remaining -= used;
        }
        return true;
    }

    public static void setMembership(ServerPlayer player, UUID partyId) {
        PartySavedData saved = data(player.level().getServer());
        UUID actual = saved.getPartyByMember(player.getUUID()).map(PartyData::id).orElse(null);
        if (!Objects.equals(partyId, actual)) throw new IllegalArgumentException("Membership must match the authoritative party record");
        if (partyId != null) saved.cancelMatch(player.getUUID());
        PartyMembership membership = RpgPlayerBridge.partyMembership(player);
        membership.setPartyId(partyId);
        membership.clearInvites();
        sync(player);
    }

    // 供匹配系統強制設定隊伍（跳過檢查）
    public static void forceSetParty(ServerPlayer player, UUID partyId) {
        setMembership(player, partyId);
    }

    public static void forceAddMember(MinecraftServer server, UUID partyId, ServerPlayer player) {
        PartySavedData saved = data(server);
        saved.getParty(partyId).ifPresent(party -> {
            if (!party.canJoin(maxMembers()) || saved.getPartyByMember(player.getUUID()).isPresent()) return;
            PartyData updated = addMember(saved, party, player.getUUID());
            setMembership(player, partyId);
            syncParty(updated, server);
        });
    }

    private static int maxMembers() {
        return RPGConfig.INSTANCE.partyMaxMembers.get();
    }

    private static void syncParty(PartyData party, MinecraftServer server) {
        for (UUID memberId : party.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member != null) {
                sync(member);
            }
        }
    }

    private static void sendError(ServerPlayer player, String key) {
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.party_error", Component.translatable(key)), false);
    }

    private static Component inviteActions(UUID partyId) {
        String id = partyId.toString();
        MutableComponent accept = Component.translatable("message.yichederrpg.party_invite_accept")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/rpg party accept " + id)));
        MutableComponent decline = Component.translatable("message.yichederrpg.party_invite_decline")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/rpg party decline " + id)));
        return Component.translatable("message.yichederrpg.party_invite_actions", accept, decline);
    }
}
