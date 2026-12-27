package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Map;

public class KillSpecificMobQuestType extends QuestType {

    public KillSpecificMobQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.kill_specific"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 3 + (int)(Math.random() * 3);
            case NORMAL -> 8 + (int)(Math.random() * 5);
            case HARD -> 15 + (int)(Math.random() * 10);
        };
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.kill_specific.description", targetAmount);
    }

    // 擴充：支持帶參數的描述生成
    public Component generateDescriptionWithParams(int targetAmount, Map<String, String> params) {
        String entityId = params.getOrDefault("entity", "minecraft:zombie");
        Component name = RpgRegistryBridge.entityType(Identifier.parse(entityId))
                .map(EntityType::getDescription)
                .orElse(Component.translatable("quest.yichederrpg.unknown_entity"));
        return Component.translatable("quest.yichederrpg.kill_specific.description_with_entity", name, targetAmount);
    }

    @Override
    public boolean matchesEvent(Object event) {
        return event instanceof LivingDeathEvent;
    }

    @Override
    public int getProgressFromEvent(Object event) {
        return 1;
    }
}
