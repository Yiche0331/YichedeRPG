package com.yichede.yichederrpg.api.quest;

import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IQuestAPI {
    
    // ==================== 任務類型註冊 ====================
    
    void registerQuestType(QuestType type);
    
    Optional<QuestType> getQuestType(String typeId);
    
    Collection<QuestType> getAllQuestTypes();
    
    // ==================== 玩家任務 ====================
    
    List<Quest> getDailyQuests(Player player);
    
    void refreshDailyQuests(Player player);

    boolean submitQuest(Player player, String questId);
    
    int getProgress(Player player, String questId);
    
    void updateProgress(Player player, String questId, int amount);
    
    void setProgress(Player player, String questId, int progress);
    
    boolean isCompleted(Player player, String questId);
    
    boolean claimReward(Player player, String questId);
    
    boolean isRewardClaimed(Player player, String questId);
    
    // ==================== 連續完成 ====================
    
    int getStreak(Player player);
    
    boolean isAllCompleted(Player player);
    
    // ==================== 任務池 ====================
    
    void addToQuestPool(QuestTemplate template);
    
    void removeFromQuestPool(String templateId);
}
