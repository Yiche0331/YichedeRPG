package com.yichede.yichederrpg.party;

import com.yichede.yichederrpg.config.RPGConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;

/** All queue/refund state belongs to the world's SavedData, never a static cross-server queue. */
public final class PartyMatchManager {
    private static final long MATCH_TIMEOUT_MS = 60_000L;
    private PartyMatchManager() {}

    public static void addPlayer(ServerPlayer player) {
        PartySavedData saved = PartyService.data(player.level().getServer());
        if (!saved.beginMatch(player.getUUID(), System.currentTimeMillis()))
            throw new IllegalStateException("Paid match admission changed on the server thread");
        player.sendSystemMessage(Component.translatable("message.yichederrpg.party_match_started"));
        PartyService.sync(player);
    }

    public static void removePlayer(ServerPlayer player) {
        if (PartyService.data(player.level().getServer()).cancelMatch(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("message.yichederrpg.party_match_cancelled"));
            deliverRefund(player);
        }
        PartyService.sync(player);
    }

    public static void disconnected(ServerPlayer player) {
        // The refund remains in the same durable ledger even if inventory delivery is impossible.
        PartyService.data(player.level().getServer()).cancelMatch(player.getUUID());
    }

    public static int deliverRefund(ServerPlayer player) {
        PartySavedData saved = PartyService.data(player.level().getServer());
        int accepted = saved.deliverRefund(player.getUUID(), offered -> {
            ItemStack stack = new ItemStack(Items.GOLD_INGOT, offered);
            player.getInventory().add(stack);
            return offered - stack.getCount();
        });
        if (accepted > 0) player.sendSystemMessage(Component.translatable(
                "message.yichederrpg.party_refund_received", accepted));
        return accepted;
    }

    public static void stop(MinecraftServer server) {
        PartySavedData saved = PartyService.data(server);
        for (UUID id : saved.matchingSnapshot().keySet()) saved.cancelMatch(id);
        // Do not deliver on shutdown: leave pending refunds persisted until next login.
        PartyService.clearSession();
    }

    public static void tick(MinecraftServer server) {
        PartySavedData saved = PartyService.data(server);
        long now = System.currentTimeMillis();
        var candidates = new ArrayList<UUID>();
        for (var entry : saved.matchingSnapshot().entrySet().stream()
                .sorted(Comparator.<java.util.Map.Entry<UUID, Long>>comparingLong(java.util.Map.Entry::getValue)
                        .thenComparing(e -> e.getKey().toString())).toList()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || saved.getPartyByMember(entry.getKey()).isPresent()
                    || now < entry.getValue() || now - entry.getValue() >= MATCH_TIMEOUT_MS) {
                saved.cancelMatch(entry.getKey());
                if (player != null) {
                    player.sendSystemMessage(Component.translatable("message.yichederrpg.party_match_timeout"));
                    deliverRefund(player);
                    PartyService.sync(player);
                }
            } else candidates.add(entry.getKey());
        }
        for (int i = 0; i + 1 < candidates.size(); i += 2) {
            UUID first = candidates.get(i), second = candidates.get(i + 1);
            ServerPlayer player1 = server.getPlayerList().getPlayer(first);
            ServerPlayer player2 = server.getPlayerList().getPlayer(second);
            if (player1 == null || player2 == null) continue;
            var party = saved.completeMatch(first, second, RPGConfig.INSTANCE.partyMaxMembers.get());
            if (party.isEmpty()) continue;
            PartyService.setMembership(player1, party.get().id());
            PartyService.setMembership(player2, party.get().id());
            player1.sendSystemMessage(Component.translatable("message.yichederrpg.party_match_success_leader"));
            player2.sendSystemMessage(Component.translatable("message.yichederrpg.party_match_success_member"));
        }
        if (server.getTickCount() % 40 == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) deliverRefund(player);
        }
    }
}

