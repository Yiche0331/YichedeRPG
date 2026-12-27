package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.party.PartyAPI;
import com.yichede.yichederrpg.progression.LifeProgression;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import java.util.*;

public final class DungeonAdmission {
    private DungeonAdmission() {}
    public static boolean check(ServerPlayer leader, DungeonManager.DungeonType type, Collection<UUID> members,
                                int level, UUID ownReservation) {
        MinecraftServer server = leader.level().getServer();
        List<String> errors = new ArrayList<>();
        var party = PartyAPI.rosterOf(server, leader.getUUID());
        Set<UUID> current = party.map(PartyAPI.Roster::members).orElse(Set.of(leader.getUUID()));
        if (!current.equals(Set.copyOf(members)) || party.isPresent() && !party.get().isLeader(leader.getUUID())) {
            errors.add("隊伍成員或隊長已變更，請重新確認");
        }
        if (members.size() > DungeonConfig.MAX_MEMBERS.get()) errors.add("超過副本人數上限 " + DungeonConfig.MAX_MEMBERS.get());
        var journal = DungeonSessionData.get(server.overworld());
        var loot = DungeonLootSavedData.get(server.overworld());
        for (UUID id : members) {
            ServerPlayer member = server.getPlayerList().getPlayer(id);
            if (member == null) { errors.add(journal.name(id) + "：離線，無法確認門票"); continue; }
            journal.remember(member);
            String name = member.getGameProfile().name();
            if (type.ticketItem != Items.AIR && !hasTicket(member, type)) errors.add(name + "：未持有 " + type.ticketItem.getName(new net.minecraft.world.item.ItemStack(type.ticketItem)).getString());
            if (member.experienceLevel < Math.max(type.minLevel, level)
                    || LifeProgression.rank(member).ordinal() < DungeonRules.rankForLevel(level)) errors.add(name + "：等級／生命位階不足（挑戰 Lv." + level + "）");
            if (!member.isAlive() || member.isSpectator()) errors.add(name + "：目前無法入場");
            UUID reserved = journal.instance(id);
            if (ModDimensions.isDungeon(member.level()) || reserved != null && !reserved.equals(ownReservation)) errors.add(name + "：已有副本場次");
            if (loot.isFull(id)) errors.add(name + "：戰利品庫已滿，請先領取");
        }
        if (!errors.isEmpty()) {
            RpgPlayerBridge.sendClientMessage(leader, Component.literal("[副本] 開啟失敗，未扣除任何成員門票：\n" + String.join("\n", errors)), false);
            return false;
        }
        return true;
    }
    public static boolean hasTicket(ServerPlayer player, DungeonManager.DungeonType type) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++)
            if (player.getInventory().getItem(i).is(type.ticketItem)) return true;
        return false;
    }
    /** Called only after validating the entire frozen roster, on the server thread. */
    public static void charge(ServerPlayer player, DungeonManager.DungeonType type) {
        if (type.ticketItem == Items.AIR) return;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (stack.is(type.ticketItem)) { stack.shrink(1); player.getInventory().setChanged(); return; }
        }
        throw new IllegalStateException("Ticket disappeared during synchronous validation");
    }
}
