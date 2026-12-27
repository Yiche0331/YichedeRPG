package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import com.yichede.yichederrpg.api.quest.QuestType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Map;

public class ExploreLocationQuestType extends QuestType {

    public ExploreLocationQuestType(Identifier id) {
        super(id, Component.translatable("quest_type.yichederrpg.explore"));
    }

    @Override
    public int generateTargetAmount(QuestDifficulty difficulty) {
        return 1;
    }

    @Override
    public Component generateDescription(int targetAmount) {
        return Component.translatable("quest.yichederrpg.explore.description");
    }

    public Component generateDescriptionWithParams(int targetAmount, Map<String, String> params) {
        String dimId = params.getOrDefault("dimension", "minecraft:overworld");
        return Component.translatable("quest.yichederrpg.explore.description_with_dimension", getDimensionDisplayName(dimId));
    }

    private String getDimensionDisplayName(String dimId) {
        return switch (dimId) {
            case "minecraft:overworld" -> "主世界";
            case "minecraft:the_nether" -> "地獄";
            case "minecraft:the_end" -> "終界";
            case "yichederrpg:rpg_hub" -> "RPG 空島";
            case "yichederrpg:dungeon_plains" -> "平原副本";
            case "yichederrpg:dungeon_desert" -> "沙漠副本";
            case "yichederrpg:dungeon_ice" -> "冰雪副本";
            case "yichederrpg:dungeon_nether" -> "地獄副本";
            case "yichederrpg:dungeon_end" -> "終界龍巢";
            case "yichederrpg:dungeon_end_outer" -> "終界外島";
            case "yichederrpg:dungeon_rift" -> "秘境生態";
            default -> dimId;
        };
    }

    @Override
    public boolean matchesEvent(Object event) {
        return event instanceof PlayerEvent.PlayerChangedDimensionEvent;
    }

    @Override
    public int getProgressFromEvent(Object event) {
        return 1;
    }
}
