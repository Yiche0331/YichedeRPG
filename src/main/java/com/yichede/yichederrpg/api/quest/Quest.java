package com.yichede.yichederrpg.api.quest;

import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

public record Quest(
    String id,
    Component displayName,
    Component description,
    String typeId, // 任務類型的字串 ID (如 yichederrpg:kill_mob)，用於跨端辨識
    QuestType type, // 任務類型物件 (可能為 null，如果客戶端尚未載入該類型)
    QuestDifficulty difficulty,
    QuestMode mode,
    boolean isDungeon,
    int targetAmount,
    int currentProgress,
    List<QuestReward> rewards,
    Map<String, String> params,
    boolean completed,
    boolean rewardClaimed
) {
    
    public double getProgressPercent() {
        if (targetAmount <= 0) return 100.0;
        return Math.min(100.0, (currentProgress * 100.0) / targetAmount);
    }
    
    public Quest withProgress(int newProgress) {
        boolean nowCompleted = newProgress >= targetAmount;
        return new Quest(id, displayName, description, typeId, type, difficulty, mode, isDungeon,
                targetAmount, newProgress, rewards, params, nowCompleted, rewardClaimed);
    }
    
    public Quest withRewardClaimed() {
        return new Quest(id, displayName, description, typeId, type, difficulty, mode, isDungeon,
                targetAmount, currentProgress, rewards, params, completed, true);
    }
}
