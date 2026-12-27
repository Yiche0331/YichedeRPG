package com.yichede.yichederrpg.skilltree.client;

import java.util.HashMap;
import java.util.Map;

public final class SkillTreeClientData {
    private static Map<String, Integer> nodeRanks = new HashMap<>();
    private static int totalPoints;
    private static int spentPoints;
    private static String advancementStageId = "";
    private static int classLevel = 1;

    private SkillTreeClientData() {
    }

    public static void update(Map<String, Integer> ranks, int total, int spent, String stageId, int level) {
        nodeRanks = new HashMap<>(ranks);
        totalPoints = Math.max(0, total);
        spentPoints = Math.max(0, spent);
        advancementStageId = stageId == null ? "" : stageId;
        classLevel = Math.max(1, level);
    }

    public static int rank(String nodeId) {
        return nodeRanks.getOrDefault(nodeId, 0);
    }

    public static int totalPoints() {
        return totalPoints;
    }

    public static int spentPoints() {
        return spentPoints;
    }

    public static int availablePoints() {
        return Math.max(0, totalPoints - spentPoints);
    }

    public static String advancementStageId() {
        return advancementStageId;
    }

    public static int classLevel() {
        return classLevel;
    }
}
