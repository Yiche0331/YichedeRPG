package com.yichede.yichederrpg.quest;

import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Map;

public final class QuestProgressHelper {
    private static final String COLLECT_ITEM_TYPE = "yichederrpg:collect_item";
    private static final String COMPOSITE_COLLECT_TYPE = "yichederrpg:composite_collect";
    private static final String UNIVERSAL_TYPE = "yichederrpg:universal";
    private static final String KILL_AND_SUBMIT_TYPE = "yichederrpg:kill_and_submit";

    private QuestProgressHelper() {
    }

    public enum Status {
        AVAILABLE,
        IN_PROGRESS,
        TURN_IN,
        COMPLETED
    }

    public static Quest forDisplay(ServerPlayer player, Quest quest) {
        if (player == null || quest == null || quest.rewardClaimed()) {
            return quest;
        }

        return switch (quest.typeId()) {
            case COLLECT_ITEM_TYPE -> collectItemDisplay(player, quest);
            case COMPOSITE_COLLECT_TYPE -> compositeCollectDisplay(player, quest);
            case UNIVERSAL_TYPE -> universalDisplay(player, quest);
            case KILL_AND_SUBMIT_TYPE -> killAndSubmitDisplay(player, quest);
            default -> quest;
        };
    }

    public static boolean isTurnInReady(ServerPlayer player, Quest quest) {
        return statusForActive(player, quest) == Status.TURN_IN;
    }

    public static Status statusForActive(ServerPlayer player, Quest quest) {
        Quest displayQuest = forDisplay(player, quest);
        return statusForDisplay(displayQuest);
    }

    public static Status statusForAvailable(Quest quest) {
        return quest == null || quest.rewardClaimed() ? Status.COMPLETED : Status.AVAILABLE;
    }

    public static Status statusForDisplay(Quest quest) {
        if (quest == null || quest.rewardClaimed()) {
            return Status.COMPLETED;
        }
        return quest.completed() ? Status.TURN_IN : Status.IN_PROGRESS;
    }

    public static boolean shouldShowOnHud(Quest quest) {
        Status status = statusForDisplay(quest);
        return status == Status.IN_PROGRESS || status == Status.TURN_IN;
    }

    public static int hudOrder(Quest quest) {
        int statusPriority = switch (statusForDisplay(quest)) {
            case TURN_IN -> 0;
            case IN_PROGRESS -> 1;
            case AVAILABLE -> 2;
            case COMPLETED -> 3;
        };
        return statusPriority * 10 + categoryPriority(quest);
    }

    public static boolean hasInventorySensitiveQuest(QuestContainer container) {
        if (container == null) {
            return false;
        }
        for (Quest quest : container.getActiveQuests().values()) {
            if (isInventorySensitiveQuest(quest)) {
                return true;
            }
        }
        return false;
    }

    private static int categoryPriority(Quest quest) {
        if (quest == null) {
            return 9;
        }
        if (SpiritVeinMainQuestManager.isMainQuest(quest)) {
            return 0;
        }
        if (TutorialQuestManager.isTutorialQuest(quest)) {
            return 1;
        }
        if (quest.isDungeon() || "yichederrpg:dungeon_complete".equals(quest.typeId())) {
            return 2;
        }
        return 3;
    }

    private static boolean isInventorySensitiveQuest(Quest quest) {
        if (quest == null || quest.rewardClaimed()) {
            return false;
        }
        return switch (quest.typeId()) {
            case COLLECT_ITEM_TYPE, COMPOSITE_COLLECT_TYPE, KILL_AND_SUBMIT_TYPE -> true;
            case UNIVERSAL_TYPE -> universalHasCollectObjective(quest.params());
            default -> false;
        };
    }

    private static Quest collectItemDisplay(ServerPlayer player, Quest quest) {
        int target = Math.max(0, quest.targetAmount());
        int current = Math.min(target, countItems(player, quest.params().get("item")));
        boolean completed = target > 0 && current >= target;
        return withState(quest, target, current, completed);
    }

    private static Quest compositeCollectDisplay(ServerPlayer player, Quest quest) {
        Map<String, String> params = quest.params();
        int count = parseInt(params.get("item_count"), 0);
        if (count <= 0) {
            return quest;
        }

        int completedRequirements = 0;
        for (int i = 0; i < count; i++) {
            String itemId = params.get("item_" + i);
            int target = parseInt(params.get("amount_" + i), 0);
            if (target > 0 && countItems(player, itemId) >= target) {
                completedRequirements++;
            }
        }

        return withState(quest, count, completedRequirements, completedRequirements >= count);
    }

    private static Quest universalDisplay(ServerPlayer player, Quest quest) {
        Map<String, String> params = quest.params();
        int count = parseInt(params.get("obj_count"), 0);
        if (count <= 0) {
            return quest;
        }

        int completedObjectives = 0;
        for (int i = 0; i < count; i++) {
            String type = params.get("obj_" + i + "_type");
            String targetId = params.get("obj_" + i + "_target");
            int target = parseInt(params.get("obj_" + i + "_amount"), 0);
            if (target <= 0) {
                continue;
            }
            int current = "kill".equals(type)
                    ? parseInt(params.get("obj_" + i + "_progress"), 0)
                    : countItems(player, targetId);
            if (current >= target) {
                completedObjectives++;
            }
        }

        return withState(quest, count, completedObjectives, completedObjectives >= count);
    }

    private static Quest killAndSubmitDisplay(ServerPlayer player, Quest quest) {
        Map<String, String> params = quest.params();
        int killTarget = parseInt(params.get("kill_amount"), quest.targetAmount());
        int submitTarget = parseInt(params.get("submit_amount"), 0);
        int kills = Math.max(0, Math.min(killTarget, quest.currentProgress()));
        boolean completed = kills >= killTarget
                && (submitTarget <= 0 || countItems(player, params.get("submit_item")) >= submitTarget);
        return withState(quest, Math.max(1, killTarget), kills, completed);
    }

    private static boolean universalHasCollectObjective(Map<String, String> params) {
        int count = parseInt(params.get("obj_count"), 0);
        for (int i = 0; i < count; i++) {
            String type = params.get("obj_" + i + "_type");
            if (!"kill".equals(type)) {
                return true;
            }
        }
        return false;
    }

    private static Quest withState(Quest quest, int targetAmount, int currentProgress, boolean completed) {
        return new Quest(
                quest.id(),
                quest.displayName(),
                quest.description(),
                quest.typeId(),
                quest.type(),
                quest.difficulty(),
                quest.mode(),
                quest.isDungeon(),
                Math.max(0, targetAmount),
                Math.max(0, currentProgress),
                quest.rewards(),
                quest.params(),
                completed,
                quest.rewardClaimed()
        );
    }

    private static int countItems(ServerPlayer player, String itemId) {
        Identifier id = safeLocation(itemId);
        if (id == null) {
            return 0;
        }
        Item item = RpgRegistryBridge.itemOrAir(id);
        if (item == Items.AIR) {
            return 0;
        }

        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                total += player.getInventory().getItem(i).getCount();
            }
        }
        return total;
    }

    private static Identifier safeLocation(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Identifier.parse(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
