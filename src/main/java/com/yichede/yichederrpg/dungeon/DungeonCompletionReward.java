package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

public final class DungeonCompletionReward {
    private DungeonCompletionReward() {}
    public static boolean grantToInstancePlayers(ServerLevel level, DungeonSavedData.InstanceInfo info, String completionId) {
        return grant(level, info, completionId, List.of());
    }
    public static Set<UUID> eligible(ServerLevel level, UUID instanceId) {
        var data = DungeonSessionData.get(level); var session = data.session(instanceId);
        if (session == null) return Set.of();
        Set<UUID> result = new LinkedHashSet<>();
        for (UUID id : DungeonSessionData.ids(session, "arrived")) {
            if (DungeonSessionData.has(session, "left", id.toString()) || DungeonSessionData.has(session, "refunded", id.toString())) continue;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            boolean present = player != null && (player.level() == level || DungeonSessions.waiting(player)) && DungeonSessions.member(player, instanceId);
            boolean reconnecting = session.getCompoundOrEmpty("offline").getLongOr(id.toString(), 0L) >= System.currentTimeMillis();
            if (present || reconnecting) result.add(id);
        }
        return result;
    }
    public static boolean grant(ServerLevel level, DungeonSavedData.InstanceInfo info, String completionId, List<ServerPlayer> ignoredRecipients) {
        var data = DungeonSessionData.get(level);
        int difficulty = data.difficulty(info.uuid()).ordinal();
        int count = DungeonRules.rewardBottles(info.targetLevel(), difficulty);
        List<ItemStack> rewards = new ArrayList<>();
        rewards.add(new ItemStack(Items.EXPERIENCE_BOTTLE, completionId.startsWith("event:") ? Math.max(2, count / 2) : count));
        if (completionId.equals("main_complete")) {
            rewards.addAll(DungeonTailBossMechanics.rewards(info.typeId(), difficulty));
            rewards.add(new ItemStack(ModItems.SPIRIT_STONE_POWDER.get(), Math.min(64, 4 + info.targetLevel() / 20 + difficulty * 4)));
            if (difficulty > 0) rewards.add(new ItemStack(ModItems.HIGH_SPIRIT_STONE.get(), difficulty));
        }
        boolean granted = false;
        for (UUID id : eligible(level, info.uuid())) {
            if (DungeonLootSavedData.get(level).grantOnce(id, info.uuid() + "/completion:" + completionId, rewards)) {
                granted = true;
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
                if (player != null) DungeonSessions.tell(player, "獎勵已保存至戰利品庫（滿庫保留待領），使用 /rpg dungeon loot 領取。");
            }
        }
        return granted;
    }
    // Persisted receipts are not erased by unloading an encounter or clearing a client-visible session.
    public static void clearInstance(UUID instanceId) {}
    public static void clearAll() {}
}
