package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.api.quest.QuestReward;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class QuestRewardResolver {
    private QuestRewardResolver() {
    }

    public static int resolveExperience(int amount, Quest quest, Player player) {
        if (quest == null || amount <= 0) {
            return 0;
        }
        int dynamicAmount = ExperienceBalance.applyDynamicQuestReward(
                amount,
                quest.difficulty(),
                rewardKindFor(quest),
                player
        );
        return ExperienceBalance.capToPlayerLevelLimit(dynamicAmount, player);
    }

    public static Quest forDisplay(Player player, Quest quest) {
        if (quest == null || quest.rewards().isEmpty()) {
            return quest;
        }

        List<QuestReward> resolvedRewards = new ArrayList<>(quest.rewards().size());
        boolean changed = false;
        for (QuestReward reward : quest.rewards()) {
            if (reward.type() == QuestReward.RewardType.EXPERIENCE) {
                int resolvedAmount = resolveExperience(reward.amount(), quest, player);
                resolvedRewards.add(QuestReward.experience(resolvedAmount));
                changed = changed || resolvedAmount != reward.amount();
            } else {
                resolvedRewards.add(reward);
            }
        }

        if (!changed) {
            return quest;
        }
        return new Quest(
                quest.id(),
                quest.displayName(),
                quest.description(),
                quest.typeId(),
                quest.type(),
                quest.difficulty(),
                quest.mode(),
                quest.isDungeon(),
                quest.targetAmount(),
                quest.currentProgress(),
                List.copyOf(resolvedRewards),
                quest.params(),
                quest.completed(),
                quest.rewardClaimed()
        );
    }

    private static ExperienceBalance.QuestRewardKind rewardKindFor(Quest quest) {
        Map<String, String> params = quest.params();
        if (SpiritVeinMainQuestManager.isMainQuest(quest)) {
            return ExperienceBalance.QuestRewardKind.MAIN_STORY;
        }
        if (TutorialQuestManager.isTutorialQuest(quest)) {
            return ExperienceBalance.QuestRewardKind.TUTORIAL;
        }
        if ((params != null && "boss".equals(params.get("quest_kind"))) || quest.id().startsWith("boss_")) {
            return ExperienceBalance.QuestRewardKind.BOSS;
        }
        if ("yichederrpg:universal".equals(quest.typeId())) {
            int objectiveCount = parseInt(params != null ? params.get("obj_count") : null, 1);
            return objectiveCount > 1
                    ? ExperienceBalance.QuestRewardKind.LONG_COMMISSION
                    : ExperienceBalance.QuestRewardKind.STANDARD;
        }
        return ExperienceBalance.QuestRewardKind.STANDARD;
    }

    private static int parseInt(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
