package com.yichede.yichederrpg.job.client;

public final class ClassQuestClientData {
    private static String advancementStageId = "";
    private static String activeAdvancementQuestId = "";
    private static int kills = 0;
    private static int secondaryProgress = 0;
    private static boolean materialsSubmitted = false;
    private static boolean trainingActive = false;
    private static boolean trainingCleared = false;
    private static int advancementTier = 0;
    private static int accumulatedGrowthLevel = 0;
    private static String firstJobSupplyFlow = "";
    private static String secondJobSupplyFlow = "";
    private static String thirdJobSupplyFlow = "";

    private ClassQuestClientData() {
    }

    public static void update(String advancementStage, String activeAdvancementQuest, int killProgress, int secondary,
                              boolean submitted, boolean training, boolean cleared, int tier, int accumulatedGrowth,
                              String firstSupplyFlow, String secondSupplyFlow, String thirdSupplyFlow) {
        advancementStageId = advancementStage == null ? "" : advancementStage;
        activeAdvancementQuestId = activeAdvancementQuest == null ? "" : activeAdvancementQuest;
        kills = Math.max(0, killProgress);
        secondaryProgress = Math.max(0, secondary);
        materialsSubmitted = submitted;
        trainingActive = training;
        trainingCleared = cleared;
        advancementTier = Math.max(0, tier);
        accumulatedGrowthLevel = Math.max(0, accumulatedGrowth);
        firstJobSupplyFlow = sanitizeFlow(firstSupplyFlow);
        secondJobSupplyFlow = sanitizeFlow(secondSupplyFlow);
        thirdJobSupplyFlow = sanitizeFlow(thirdSupplyFlow);
    }

    public static String getAdvancementStageId() {
        return advancementStageId;
    }

    public static String getActiveAdvancementQuestId() {
        return activeAdvancementQuestId;
    }

    public static boolean hasActiveAdvancementQuest() {
        return !activeAdvancementQuestId.isBlank();
    }

    public static int getKills() {
        return kills;
    }

    public static int getSecondaryProgress() {
        return secondaryProgress;
    }

    public static boolean isMaterialsSubmitted() {
        return materialsSubmitted;
    }

    public static boolean isTrainingActive() {
        return trainingActive;
    }

    public static boolean isTrainingCleared() {
        return trainingCleared;
    }

    public static int getAdvancementTier() {
        return advancementTier;
    }

    public static int getAccumulatedGrowthLevel() {
        return accumulatedGrowthLevel;
    }

    public static int totalGrowthLevel(int currentLevel) {
        return Math.max(accumulatedGrowthLevel, Math.max(1, currentLevel));
    }

    public static String getStarterSupplyFlow(int tier) {
        return switch (tier) {
            case 1 -> firstJobSupplyFlow;
            case 2 -> secondJobSupplyFlow;
            case 3 -> thirdJobSupplyFlow;
            default -> "";
        };
    }

    public static boolean hasClaimedStarterSupply(int tier) {
        return !getStarterSupplyFlow(tier).isBlank();
    }

    private static String sanitizeFlow(String flowId) {
        return flowId == null ? "" : flowId.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
