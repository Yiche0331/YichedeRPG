package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

public class KillMobQuestType extends QuestType {
    
    public KillMobQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.kill_mob"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 5 + (int)(Math.random() * 5);
            case NORMAL -> 15 + (int)(Math.random() * 10);
            case HARD -> 30 + (int)(Math.random() * 20);
        };
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.kill_mob.description", targetAmount);
    }

    @Override
    public boolean matchesEvent(Object event) {
        if (event instanceof LivingDeathEvent deathEvent) {
            // 排除玩家自己死亡
            return !(deathEvent.getEntity() instanceof net.minecraft.world.entity.player.Player);
        }
        return false;
    }

    @Override
    public int getProgressFromEvent(Object event) {
        return 1;
    }
}
