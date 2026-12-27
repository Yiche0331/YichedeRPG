package com.yichede.yichederrpg.job.client;

import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.job.AdvancementStage;
import com.yichede.yichederrpg.job.PlayerClass;
import net.minecraft.network.chat.Component;

public final class ClassProgressText {
    private ClassProgressText() {
    }

    public static Component levelDisplay(int level) {
        return Component.translatable("life_growth.yichederrpg.level",
                Component.translatable(com.yichede.yichederrpg.progression.LifeProgressionClient.rank().translationKey()),
                Math.clamp(level, 1, 500));
    }

    public static PlayerClass currentClass() {
        return com.yichede.yichederrpg.progression.LifeProgression.equipmentBand(
                com.yichede.yichederrpg.progression.LifeProgressionClient.rank());
    }

    public static Component growthDisplay(int level) {
        return Component.translatable("screen.yichederrpg.progress.total_growth_level", totalGrowthLevel(level));
    }

    public static int totalGrowthLevel(int level) {
        return Math.clamp(level, 1, 500);
    }

    private static int accumulatedGrowthLevel(PlayerClass playerClass) {
        return Math.max(ClassQuestClientData.getAccumulatedGrowthLevel(),
                playerClass.minimumAccumulatedGrowthLevel());
    }

    private static String levelDisplayKey(PlayerClass playerClass) {
        if (playerClass.isFirstJob()) {
            return "screen.yichederrpg.progress.first_advancement_level";
        }
        if (playerClass.isApprentice()) {
            return "screen.yichederrpg.progress.apprentice_level";
        }
        return "screen.yichederrpg.progress.novice_level";
    }

    private static Component advancementDisplayName(PlayerClass playerClass, int tier) {
        if (playerClass != null && playerClass != PlayerClass.NONE) {
            return playerClass.displayName();
        }
        return switch (Math.max(0, tier)) {
            case 1 -> PlayerClass.WARRIOR.displayName();
            case 2 -> PlayerClass.SWORD_GUARD.displayName();
            case 3 -> PlayerClass.SWORD_SAINT.displayName();
            default -> PlayerClass.NONE.displayName();
        };
    }

    private static String advancementStageId() {
        String stageId = ClassQuestClientData.getAdvancementStageId();
        if (stageId == null || stageId.isBlank()) {
            stageId = AttributeClientData.getPlayerClassId();
        }
        return stageId == null ? "" : stageId;
    }
}
