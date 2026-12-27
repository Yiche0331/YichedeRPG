package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Map;

public class UniversalQuestType extends QuestType {

    public UniversalQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.universal"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        return 1;
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.universal.description");
    }

    public Component generateDescriptionWithParams(int targetAmount, Map<String, String> params) {
        if ("boss".equals(params.get("quest_kind"))) {
            return Component.translatable("quest.yichederrpg.universal.boss_description");
        }
        return Component.translatable("quest.yichederrpg.universal.default_description");
    }

    @Override
    public boolean matchesEvent(Object event) {
        return event instanceof LivingDeathEvent;
    }

    @Override
    public int getProgressFromEvent(Object event) {
        return 0;
    }
}
