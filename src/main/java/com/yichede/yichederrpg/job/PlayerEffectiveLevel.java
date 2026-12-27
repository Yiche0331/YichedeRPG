package com.yichede.yichederrpg.job;

import com.yichede.yichederrpg.job.client.ClassQuestClientData;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;

public final class PlayerEffectiveLevel {
    public static final int FIRST_JOB_BASE_LEVEL = 100;

    private PlayerEffectiveLevel() {
    }

    public static int forDungeonScaling(ServerPlayer player) {
        return totalGrowthLevel(player);
    }

    public static int totalGrowthLevel(Player player) {
        return Math.clamp(player.experienceLevel, 1, com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL);
    }

    public static int averageForDungeonScaling(Collection<ServerPlayer> players) {
        if (players.isEmpty()) {
            return 1;
        }
        int total = 0;
        for (ServerPlayer player : players) {
            total += forDungeonScaling(player);
        }
        return Math.max(1, total / players.size());
    }
}
