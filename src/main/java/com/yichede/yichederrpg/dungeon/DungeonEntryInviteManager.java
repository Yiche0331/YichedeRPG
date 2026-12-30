package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.party.PartyAPI;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class DungeonEntryInviteManager {

    private static final long RESPONSE_WINDOW_MS = 30_000L;
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private DungeonEntryInviteManager() {}

    public static void start(MinecraftServer server, ServerPlayer leader, PartyAPI.Roster party, DungeonManager.DungeonType type,
                             int challenge, DungeonDifficulty difficulty) {
        expireSessions(server, System.currentTimeMillis());
        SESSIONS.values().removeIf(s -> s.leaderId.equals(leader.getUUID()));
        boolean leaderGm = RpgGmTestMode.isEnabled(leader);

        if (!leaderGm && leader.experienceLevel < type.minLevel) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_level_required", type.minLevel), false);
            return;
        }

        UUID sessionId = UUID.randomUUID();
        Set<UUID> pending = new HashSet<>();
        Set<UUID> accepted = new HashSet<>();
        accepted.add(leader.getUUID());

        Component dungeonName = Component.translatable("dungeon.yichederrpg." + type.id);
        for (UUID memberId : party.members()) {
            if (memberId.equals(leader.getUUID())) {
                continue;
            }
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member == null) {
                continue;
            }
            if (!leaderGm && !RpgGmTestMode.isEnabled(member) && member.experienceLevel < type.minLevel) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(member, Component.translatable("message.yichederrpg.dungeon_level_required", type.minLevel), false);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_member_level_required", member.getDisplayName(), type.minLevel), false);
                continue;
            }
            pending.add(memberId);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(member, Component.translatable("message.yichederrpg.dungeon_invite_received", leader.getDisplayName(), dungeonName), false);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(member, inviteActions(sessionId), false);
        }

        if (pending.isEmpty()) {
            DungeonManager.enterDungeonWithConfirmedMembers(leader, type, accepted, challenge, difficulty);
            return;
        }

        SESSIONS.put(sessionId, new Session(sessionId, leader.getUUID(), type, accepted, pending, System.currentTimeMillis() + RESPONSE_WINDOW_MS, challenge, difficulty));
        for (UUID id : party.members()) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            if (member != null) com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(member,
                    Component.literal("[副本確認] Lv." + challenge + "／" + difficulty.getDisplayName() + "，每人各付 1 張門票；有人拒絕或逾時則全隊取消。"), false);
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_invite_started", dungeonName, pending.size()), false);
    }

    private static Session response(MinecraftServer server, ServerPlayer player, UUID sessionId) {
        expireSessions(server, System.currentTimeMillis());
        Session session = SESSIONS.get(sessionId);
        if (session != null && session.pending.remove(player.getUUID())) return session;
        RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_invite_expired"), false);
        return null;
    }

    public static void accept(MinecraftServer server, ServerPlayer player, UUID sessionId) {
        Session session = response(server, player, sessionId);
        if (session == null) return;
        session.accepted.add(player.getUUID());
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_invite_accepted"), false);

        ServerPlayer leader = server.getPlayerList().getPlayer(session.leaderId);
        if (leader != null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_invite_accepted_by", player.getDisplayName()), false);
        }
        if (session.pending.isEmpty()) {
            finish(server, session);
        }
    }

    public static void decline(MinecraftServer server, ServerPlayer player, UUID sessionId) {
        Session session = response(server, player, sessionId);
        if (session == null) return;
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_invite_declined"), false);

        ServerPlayer leader = server.getPlayerList().getPlayer(session.leaderId);
        if (leader != null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(leader, Component.translatable("message.yichederrpg.dungeon_invite_declined_by", player.getDisplayName()), false);
        }
        SESSIONS.remove(sessionId);
        tellParty(server, session, "message.yichederrpg.dungeon_entry_cancelled");
    }

    public static void tick(MinecraftServer server) {
        expireSessions(server, System.currentTimeMillis());
    }

    public static void clear() {
        SESSIONS.clear();
    }

    public static void cancel(MinecraftServer server, ServerPlayer player) {
        if (!cancelForMember(server, player.getUUID())) DungeonSessions.tell(player, "目前沒有待確認的邀請。");
    }

    static boolean cancelForMember(MinecraftServer server, UUID member) {
        return SESSIONS.values().removeIf(s -> {
            if (!s.pending.contains(member) && !s.accepted.contains(member)) return false;
            tellParty(server, s, "message.yichederrpg.dungeon_entry_cancelled");
            return true;
        });
    }

    private static void expireSessions(MinecraftServer server, long now) {
        Iterator<Session> iterator = SESSIONS.values().iterator();
        while (iterator.hasNext()) {
            Session session = iterator.next();
            if (session.isExpired(now)) {
                iterator.remove();
                tellParty(server, session, "message.yichederrpg.dungeon_invite_timeout");
            }
        }
    }

    private static void tellParty(MinecraftServer server, Session session, String key) {
        Component message = Component.translatable(key);
        for (UUID id : session.accepted) RpgPlayerBridge.sendClientMessage(server.getPlayerList().getPlayer(id), message, false);
        for (UUID id : session.pending) RpgPlayerBridge.sendClientMessage(server.getPlayerList().getPlayer(id), message, false);
    }

    private static void finish(MinecraftServer server, Session session) {
        SESSIONS.remove(session.id);
        ServerPlayer leader = server.getPlayerList().getPlayer(session.leaderId);
        if (leader != null) {
            DungeonManager.enterDungeonWithConfirmedMembers(leader, session.type, session.accepted, session.challenge, session.difficulty);
        } else {
            tellParty(server, session, "message.yichederrpg.dungeon_entry_cancelled");
        }
    }

    private static Component inviteActions(UUID sessionId) {
        String id = sessionId.toString();
        MutableComponent accept = Component.translatable("message.yichederrpg.dungeon_invite_accept")
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/rpg dungeon accept " + id)));
        MutableComponent decline = Component.translatable("message.yichederrpg.dungeon_invite_decline")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand("/rpg dungeon decline " + id)));
        return Component.translatable("message.yichederrpg.dungeon_invite_actions", accept, decline);
    }

    private record Session(
            UUID id,
            UUID leaderId,
            DungeonManager.DungeonType type,
            Set<UUID> accepted,
            Set<UUID> pending,
            long expiresAt,
            int challenge,
            DungeonDifficulty difficulty
    ) {
        boolean isExpired(long now) {
            return now >= expiresAt;
        }
    }
}
