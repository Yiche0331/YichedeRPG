package com.yichede.yichederrpg.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.quest.*;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.*;

public class QuestContainer {
    
    // Quest Codec
    public static final Codec<Quest> QUEST_CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.STRING.fieldOf("id").forGetter(Quest::id),
                    ComponentSerialization.CODEC.fieldOf("displayName").forGetter(Quest::displayName),
                    ComponentSerialization.CODEC.fieldOf("description").forGetter(Quest::description),
                    Codec.STRING.fieldOf("typeId").forGetter(Quest::typeId), // 編解碼字串 ID
                    QuestDifficulty.CODEC.fieldOf("difficulty").forGetter(Quest::difficulty),
                    QuestMode.CODEC.fieldOf("mode").forGetter(Quest::mode),
                    Codec.BOOL.fieldOf("isDungeon").forGetter(Quest::isDungeon),
                    Codec.INT.fieldOf("targetAmount").forGetter(Quest::targetAmount),
                    Codec.INT.fieldOf("currentProgress").forGetter(Quest::currentProgress),
                    Codec.list(QuestReward.CODEC).fieldOf("rewards").forGetter(Quest::rewards),
                    Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("params").forGetter(Quest::params),
                    Codec.BOOL.fieldOf("completed").forGetter(Quest::completed),
                    Codec.BOOL.fieldOf("rewardClaimed").forGetter(Quest::rewardClaimed)
            ).apply(instance, (id, name, desc, typeId, diff, mode, isDungeon, target, progress, rewards, params, comp, claimed) -> {
                // 嘗試找回物件，找不回也沒關係，有 typeId 就能判定
                QuestType type = RPGSystemAPI.getQuestAPI()
                        .flatMap(api -> api.getQuestType(typeId))
                        .orElse(null);
                return new Quest(id, name, desc, typeId, type, diff, mode, isDungeon, target, progress, rewards, params, comp, claimed);
            })
    );

    public static final MapCodec<QuestContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.list(QUEST_CODEC).fieldOf("availableQuests").forGetter(c -> c.availableQuests),
                    Codec.unboundedMap(Codec.STRING, QUEST_CODEC).fieldOf("activeQuests").forGetter(c -> c.activeQuests),
                    Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("activeRefreshAges", Map.of()).forGetter(c -> c.activeRefreshAges),
                    Codec.list(Codec.STRING).fieldOf("history").forGetter(c -> c.recentHistory),
                    Codec.LONG.fieldOf("lastRefresh").forGetter(c -> c.lastRefreshTime),
                    Codec.INT.fieldOf("streak").forGetter(c -> c.streak)
            ).apply(instance, (available, active, ages, history, refresh, streak) -> {
                QuestContainer container = new QuestContainer();
                container.availableQuests.addAll(available);
                container.activeQuests.putAll(active);
                container.activeRefreshAges.putAll(ages);
                container.recentHistory.addAll(history);
                container.lastRefreshTime = refresh;
                container.streak = streak;
                return container;
            })
    );
    
    private final List<Quest> availableQuests = new ArrayList<>();
    private final Map<String, Quest> activeQuests = new HashMap<>();
    private final Map<String, Integer> activeRefreshAges = new HashMap<>();
    private final List<String> recentHistory = new ArrayList<>();
    
    private long lastRefreshTime = 0;
    private int streak = 0;
    
    // ==================== 任務管理 ====================

    public List<Quest> getAvailableQuests() {
        return availableQuests;
    }

    public void setAvailableQuests(List<Quest> quests) {
        this.availableQuests.clear();
        this.availableQuests.addAll(quests);
    }

    public Map<String, Quest> getActiveQuests() {
        return activeQuests;
    }

    public void acceptQuest(Quest quest) {
        activeQuests.put(quest.id(), quest);
        activeRefreshAges.put(quest.id(), 0);
        availableQuests.removeIf(q -> q.id().equals(quest.id()));
    }

    public void abandonQuest(String questId) {
        activeQuests.remove(questId);
        activeRefreshAges.remove(questId);
    }

    public void completeQuest(String questId) {
        Quest q = activeQuests.remove(questId);
        activeRefreshAges.remove(questId);
        if (q != null) {
            recentHistory.add(0, q.id());
            if (recentHistory.size() > 20) {
                recentHistory.remove(recentHistory.size() - 1);
            }
        }
    }
    
    public int getProgress(String questId) {
        Quest q = activeQuests.get(questId);
        return q != null ? q.currentProgress() : 0;
    }
    
    public void updateQuest(Quest quest) {
        if (activeQuests.containsKey(quest.id())) {
            activeQuests.put(quest.id(), quest);
        }
    }
    
    // ==================== 刷新相關 ====================
    
    public long getLastRefreshTime() {
        return lastRefreshTime;
    }
    
    public void setLastRefreshTime(long time) {
        this.lastRefreshTime = time;
    }
    
    public void clearAvailableQuests() {
        availableQuests.clear();
    }

    public void clearAllQuests() {
        availableQuests.clear();
        activeQuests.clear();
        activeRefreshAges.clear();
    }

    public void ageActiveQuestsAndRemoveExpired(int maxRefreshes) {
        Iterator<String> iterator = new ArrayList<>(activeQuests.keySet()).iterator();
        while (iterator.hasNext()) {
            String questId = iterator.next();
            Quest quest = activeQuests.get(questId);
            if (TutorialQuestManager.isTutorialQuest(quest) || SpiritVeinMainQuestManager.isMainQuest(quest)) {
                continue;
            }
            int age = activeRefreshAges.getOrDefault(questId, 0) + 1;
            if (age >= maxRefreshes) {
                activeQuests.remove(questId);
                activeRefreshAges.remove(questId);
            } else {
                activeRefreshAges.put(questId, age);
            }
        }
    }

    public List<String> getRecentHistory() {
        return recentHistory;
    }
    
    // ==================== 連續完成 ====================
    
    public int getStreak() {
        return streak;
    }
    
    public void setStreak(int streak) {
        this.streak = streak;
    }
    
    public void incrementStreak() {
        this.streak++;
    }
    
    public void resetStreak() {
        this.streak = 0;
    }
    
    // ==================== 複製方法 ====================
    
    public void copyFrom(QuestContainer other) {
        this.availableQuests.clear();
        this.availableQuests.addAll(other.availableQuests);
        
        this.activeQuests.clear();
        this.activeQuests.putAll(other.activeQuests);

        this.activeRefreshAges.clear();
        this.activeRefreshAges.putAll(other.activeRefreshAges);
        
        this.recentHistory.clear();
        this.recentHistory.addAll(other.recentHistory);
        
        this.lastRefreshTime = other.lastRefreshTime;
        this.streak = other.streak;
    }
}
