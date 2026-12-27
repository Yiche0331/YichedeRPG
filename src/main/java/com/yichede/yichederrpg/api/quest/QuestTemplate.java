package com.yichede.yichederrpg.api.quest;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record QuestTemplate(
    Identifier id,
    Component displayName,
    String questTypeId,
    List<QuestDifficulty> allowedDifficulties,
    QuestMode mode,
    boolean isDungeon,
    Map<String, String> params, // 新增參數 Map
    int weight
) {
    
    public static Builder builder(Identifier id, Component displayName, String questTypeId) {
        return new Builder(id, displayName, questTypeId);
    }
    
    public static class Builder {
        private final Identifier id;
        private final Component displayName;
        private final String questTypeId;
        private List<QuestDifficulty> allowedDifficulties = List.of(
                QuestDifficulty.EASY, QuestDifficulty.NORMAL, QuestDifficulty.HARD);
        private QuestMode mode = QuestMode.SOLO;
        private boolean isDungeon = false;
        private final Map<String, String> params = new HashMap<>();
        private int weight = 100;
        
        private Builder(Identifier id, Component displayName, String questTypeId) {
            this.id = id;
            this.displayName = displayName;
            this.questTypeId = questTypeId;
        }
        
        public Builder difficulties(QuestDifficulty... difficulties) {
            this.allowedDifficulties = List.of(difficulties);
            return this;
        }

        public Builder mode(QuestMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder dungeon(boolean isDungeon) {
            this.isDungeon = isDungeon;
            return this;
        }

        public Builder param(String key, String value) {
            this.params.put(key, value);
            return this;
        }
        
        public Builder weight(int weight) {
            this.weight = weight;
            return this;
        }
        
        public QuestTemplate build() {
            return new QuestTemplate(id, displayName, questTypeId, allowedDifficulties, mode, isDungeon, Map.copyOf(params), weight);
        }
    }
}
