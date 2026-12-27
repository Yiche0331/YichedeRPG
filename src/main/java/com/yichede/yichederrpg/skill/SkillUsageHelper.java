package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.skill.LearnedSkill;
import com.yichede.yichederrpg.alchemy.AlchemyEffectManager;
import com.yichede.yichederrpg.network.packet.SyncSkillsPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SkillUsageHelper {

    private static final long MIN_SYNC_INTERVAL_TICKS = 5L;
    private static final Map<UUID, Long> LAST_SYNC_TICK = new ConcurrentHashMap<>();
    private static final Set<UUID> PENDING_SYNC = ConcurrentHashMap.newKeySet();

    private SkillUsageHelper() {
    }

    public static boolean recordTrigger(Player player, String skillId) {
        if (player == null || skillId == null || skillId.isEmpty() || player.level().isClientSide()) {
            return false;
        }

        SkillContainer container = RpgPlayerBridge.skills(player);
        LearnedSkill learned = container.getLearnedSkill(skillId);
        if (learned == null) {
            return false;
        }

        int triggerCount = AlchemyEffectManager.consumeSkillUsageTriggerCount(player);
        LearnedSkill updated = learned;
        for (int i = 0; i < triggerCount; i++) {
            updated = updated.incrementUsage();
        }
        container.updateLearnedSkill(skillId, updated);
        requestSync(player);
        return true;
    }

    public static void flushPendingSync(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        UUID playerId = serverPlayer.getUUID();
        if (!PENDING_SYNC.contains(playerId)) {
            return;
        }

        long currentTick = serverPlayer.level().getGameTime();
        Long lastSyncTick = LAST_SYNC_TICK.get(playerId);
        if (lastSyncTick != null && currentTick - lastSyncTick < MIN_SYNC_INTERVAL_TICKS) {
            return;
        }

        PENDING_SYNC.remove(playerId);
        syncNow(serverPlayer, currentTick);
    }

    public static void clear(Player player) {
        UUID playerId = player.getUUID();
        LAST_SYNC_TICK.remove(playerId);
        PENDING_SYNC.remove(playerId);
    }

    private static void requestSync(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        UUID playerId = serverPlayer.getUUID();
        long currentTick = serverPlayer.level().getGameTime();
        Long lastSyncTick = LAST_SYNC_TICK.get(playerId);
        if (lastSyncTick == null || currentTick - lastSyncTick >= MIN_SYNC_INTERVAL_TICKS) {
            PENDING_SYNC.remove(playerId);
            syncNow(serverPlayer, currentTick);
            return;
        }

        PENDING_SYNC.add(playerId);
    }

    private static void syncNow(ServerPlayer player, long currentTick) {
        LAST_SYNC_TICK.put(player.getUUID(), currentTick);
        SyncSkillsPacket.sync(player);
    }
}
