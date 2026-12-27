package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

import java.util.Map;

public class CollectItemQuestType extends QuestType {

    public CollectItemQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.collect_item"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 10 + (int)(Math.random() * 10);
            case NORMAL -> 32 + (int)(Math.random() * 32);
            case HARD -> 64 + (int)(Math.random() * 64);
        };
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.collect_item.description", targetAmount);
    }

    public Component generateDescriptionWithParams(int targetAmount, Map<String, String> params) {
        String itemId = params.getOrDefault("item", "minecraft:oak_log");
        var opt = RpgRegistryBridge.item(Identifier.parse(itemId));
        Component itemName = opt
                .map(item -> item.getName(new ItemStack(item)))
                .orElse(Component.translatable("quest.yichederrpg.unknown_item"));
        return Component.translatable("quest.yichederrpg.collect_item.description_with_item", itemName, targetAmount);
    }

    @Override
    public boolean matchesEvent(Object event) {
        return false;
    }

    @Override
    public int getProgressFromEvent(Object event) {
        return 0;
    }
}
