package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Map;

public class DungeonCompleteQuestType extends QuestType {

    public DungeonCompleteQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.dungeon_complete"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 1;
            case NORMAL -> 3 + (int)(Math.random() * 2);
            case HARD -> 5 + (int)(Math.random() * 5);
        };
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.dungeon_complete.description");
    }

    public Component generateDescriptionWithParams(int targetAmount, Map<String, String> params) {
        String biomeKey = params.getOrDefault("biome", "plains");
        return Component.translatable("quest.yichederrpg.dungeon_complete.description_with_params", biomeKey, targetAmount);
    }

    @Override
    public boolean matchesEvent(Object event) {
        // 這裡需要一個自定義的 DungeonCompleteEvent，或者在玩家離開副本且副本清空時觸發
        return event instanceof String && "dungeon_complete".equals(event);
    }

    @Override
    public int getProgressFromEvent(Object event) {
        return 1;
    }
}
