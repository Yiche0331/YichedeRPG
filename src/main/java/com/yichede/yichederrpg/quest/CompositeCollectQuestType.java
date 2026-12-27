package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Map;

public class CompositeCollectQuestType extends QuestType {

    public CompositeCollectQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.composite_collect"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        // 對於複合型，targetAmount 可以作為難度係數，具體數量寫在 params 裡
        return switch (difficulty) {
            case EASY -> 1;
            case NORMAL -> 2;
            case HARD -> 3;
        };
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.composite_collect.description");
    }

    public Component generateDescriptionWithParams(int targetAmount, Map<String, String> params) {
        return Component.translatable("quest.yichederrpg.composite_collect.description_with_params");
    }

    @Override
    public boolean matchesEvent(Object event) {
        return false; // 不透過事件增加進度
    }

    @Override
    public int getProgressFromEvent(Object event) {
        return 0;
    }
}
