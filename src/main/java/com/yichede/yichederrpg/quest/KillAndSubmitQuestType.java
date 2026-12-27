package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Map;

public class KillAndSubmitQuestType extends QuestType {

    public KillAndSubmitQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.kill_and_submit"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        // 這種類型會使用 params 來定義具體數量，這裡只是一個預設值
        return switch (difficulty) {
            case EASY -> 5;
            case NORMAL -> 10;
            case HARD -> 20;
        };
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.kill_and_submit.description");
    }

    public Component generateDescriptionWithParams(int currentProgress, Map<String, String> params) {
        String entityId = params.getOrDefault("kill_entity", "minecraft:zombie");
        int killAmount = Integer.parseInt(params.getOrDefault("kill_amount", "10"));
        String itemId = params.getOrDefault("submit_item", "minecraft:bone");
        int submitAmount = Integer.parseInt(params.getOrDefault("submit_amount", "10"));

        Component mobName = RpgRegistryBridge.entityType(Identifier.parse(entityId))
                .map(EntityType::getDescription)
                .orElse(Component.translatable("quest.yichederrpg.unknown_mob"));

        Component itemName = RpgRegistryBridge.item(Identifier.parse(itemId))
                .map(item -> item.getName(new ItemStack(item)))
                .orElse(Component.translatable("quest.yichederrpg.unknown_item"));

        // 使用 currentProgress 顯示擊殺進度
        return Component.translatable("quest.yichederrpg.kill_and_submit.description_with_params", mobName, currentProgress, killAmount, submitAmount, itemName);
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
