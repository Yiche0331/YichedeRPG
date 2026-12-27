package com.yichede.yichederrpg.job;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class ClassQuestContainer {
    public static final MapCodec<ClassQuestContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    PlayerClass.CODEC.optionalFieldOf("advancementStage", PlayerClass.NONE).forGetter(c -> c.advancementStage),
                    PlayerClass.CODEC.optionalFieldOf("activeAdvancementQuest", PlayerClass.NONE).forGetter(c -> c.activeAdvancementQuest),
                    Codec.INT.optionalFieldOf("kills", 0).forGetter(c -> c.kills),
                    Codec.INT.optionalFieldOf("secondaryProgress", 0).forGetter(c -> c.secondaryProgress),
                    Codec.BOOL.optionalFieldOf("materialsSubmitted", false).forGetter(c -> c.materialsSubmitted),
                    Codec.BOOL.optionalFieldOf("trainingActive", false).forGetter(c -> c.trainingActive),
                    Codec.STRING.optionalFieldOf("trainingMobUuid", "").forGetter(c -> c.trainingMobUuid),
                    Codec.BOOL.optionalFieldOf("trainingCleared", false).forGetter(c -> c.trainingCleared),
                    Codec.INT.optionalFieldOf("advancementTier", 0).forGetter(c -> c.advancementTier),
                    Codec.INT.optionalFieldOf("accumulatedGrowthLevel", 0).forGetter(c -> c.accumulatedGrowthLevel),
                    Codec.STRING.optionalFieldOf("firstJobSupplyFlow", "").forGetter(c -> c.firstJobSupplyFlow),
                    Codec.STRING.optionalFieldOf("secondJobSupplyFlow", "").forGetter(c -> c.secondJobSupplyFlow),
                    Codec.STRING.optionalFieldOf("thirdJobSupplyFlow", "").forGetter(c -> c.thirdJobSupplyFlow)
            ).apply(instance, (advancementStage, activeAdvancementQuest, kills,
                               secondaryProgress, materialsSubmitted, trainingActive, trainingMobUuid,
                               trainingCleared, advancementTier, accumulatedGrowthLevel,
                               firstJobSupplyFlow, secondJobSupplyFlow, thirdJobSupplyFlow) -> {
                ClassQuestContainer container = new ClassQuestContainer();
                PlayerClass resolvedStage = normalizeProgressionValue(advancementStage);
                container.advancementStage = resolvedStage;
                container.activeAdvancementQuest = normalizeProgressionValue(activeAdvancementQuest);
                container.kills = Math.max(0, kills);
                container.secondaryProgress = Math.max(0, secondaryProgress);
                container.materialsSubmitted = materialsSubmitted;
                container.trainingActive = trainingActive;
                container.trainingMobUuid = trainingMobUuid == null ? "" : trainingMobUuid;
                container.trainingCleared = trainingCleared;
                container.advancementTier = Math.max(0, Math.max(advancementTier, resolvedStage.tier()));
                container.accumulatedGrowthLevel = Math.max(0,
                        Math.max(accumulatedGrowthLevel, resolvedStage.minimumAccumulatedGrowthLevel()));
                container.firstJobSupplyFlow = sanitizeFlow(firstJobSupplyFlow);
                container.secondJobSupplyFlow = sanitizeFlow(secondJobSupplyFlow);
                container.thirdJobSupplyFlow = sanitizeFlow(thirdJobSupplyFlow);
                return container;
            })
    );

    private PlayerClass advancementStage = PlayerClass.NONE;
    private PlayerClass activeAdvancementQuest = PlayerClass.NONE;
    private int kills = 0;
    private int secondaryProgress = 0;
    private boolean materialsSubmitted = false;
    private boolean trainingActive = false;
    private String trainingMobUuid = "";
    private boolean trainingCleared = false;
    private int advancementTier = 0;
    private int accumulatedGrowthLevel = 0;
    private String firstJobSupplyFlow = "";
    private String secondJobSupplyFlow = "";
    private String thirdJobSupplyFlow = "";

    public PlayerClass getAdvancementStage() {
        return normalizeProgressionValue(advancementStage);
    }

    public PlayerClass getCurrentClass() {
        return getAdvancementStage();
    }

    public boolean hasAdvancementStage() {
        return getAdvancementStage() != PlayerClass.NONE;
    }

    public boolean hasClass() {
        return hasAdvancementStage();
    }

    public void setAdvancementStage(PlayerClass advancementStage) {
        PlayerClass safeStage = normalizeProgressionValue(advancementStage);
        this.advancementStage = safeStage;
        int safeTier = Math.max(0, safeStage.tier());
        this.advancementTier = safeTier;
        this.accumulatedGrowthLevel = Math.max(
                accumulatedGrowthLevel,
                safeStage.minimumAccumulatedGrowthLevel()
        );
    }

    public void setCurrentClass(PlayerClass currentClass) {
        setAdvancementStage(currentClass);
    }

    public int getAdvancementTier() {
        return Math.max(0, Math.max(advancementTier, getAdvancementStage().tier()));
    }

    public int getClassTier() {
        return getAdvancementTier();
    }

    public void setAdvancementTier(int advancementTier) {
        int safeTier = Math.max(0, Math.max(advancementTier, getAdvancementStage().tier()));
        this.advancementTier = safeTier;
    }

    public void setClassTier(int classTier) {
        setAdvancementTier(classTier);
    }

    public int getAccumulatedGrowthLevel() {
        return Math.max(0, Math.max(accumulatedGrowthLevel, getAdvancementStage().minimumAccumulatedGrowthLevel()));
    }

    public void addAccumulatedGrowthLevel(int levels) {
        accumulatedGrowthLevel = Math.max(0, getAccumulatedGrowthLevel() + Math.max(0, levels));
    }

    public int totalGrowthLevel(int currentLevel) {
        return Math.max(getAccumulatedGrowthLevel(), Math.max(1, currentLevel));
    }

    public String getStarterSupplyFlow(int tier) {
        return switch (tier) {
            case 1 -> firstJobSupplyFlow;
            case 2 -> secondJobSupplyFlow;
            case 3 -> thirdJobSupplyFlow;
            default -> "";
        };
    }

    public boolean hasClaimedStarterSupply(int tier) {
        return !getStarterSupplyFlow(tier).isBlank();
    }

    public void setStarterSupplyFlow(int tier, String flowId) {
        String safeFlow = sanitizeFlow(flowId);
        switch (tier) {
            case 1 -> firstJobSupplyFlow = safeFlow;
            case 2 -> secondJobSupplyFlow = safeFlow;
            case 3 -> thirdJobSupplyFlow = safeFlow;
            default -> {
                // No starter supply exists for other tiers.
            }
        }
    }

    public PlayerClass getActiveAdvancementQuest() {
        return normalizeProgressionValue(activeAdvancementQuest);
    }

    public PlayerClass getActiveQuest() {
        return getActiveAdvancementQuest();
    }

    public boolean hasActiveAdvancementQuest() {
        return getActiveAdvancementQuest() != PlayerClass.NONE;
    }

    public boolean hasActiveQuest() {
        return hasActiveAdvancementQuest();
    }

    public void startAdvancementQuest(PlayerClass advancementStage) {
        PlayerClass safeStage = normalizeProgressionValue(advancementStage);
        this.activeAdvancementQuest = safeStage;
        resetQuestProgress();
    }

    public void startQuest(PlayerClass playerClass) {
        startAdvancementQuest(playerClass);
    }

    public void clearAdvancementQuest() {
        this.activeAdvancementQuest = PlayerClass.NONE;
        resetQuestProgress();
    }

    public void clearQuest() {
        clearAdvancementQuest();
    }

    private void resetQuestProgress() {
        this.kills = 0;
        this.secondaryProgress = 0;
        this.materialsSubmitted = false;
        this.trainingActive = false;
        this.trainingMobUuid = "";
        this.trainingCleared = false;
    }

    public int getKills() {
        return kills;
    }

    public boolean addKill(int max) {
        int before = kills;
        kills = Math.min(Math.max(0, max), kills + 1);
        return kills != before;
    }

    public int getSecondaryProgress() {
        return secondaryProgress;
    }

    public boolean addSecondaryProgress(int max) {
        int before = secondaryProgress;
        secondaryProgress = Math.min(Math.max(0, max), secondaryProgress + 1);
        return secondaryProgress != before;
    }

    public boolean isMaterialsSubmitted() {
        return materialsSubmitted;
    }

    public void setMaterialsSubmitted(boolean materialsSubmitted) {
        this.materialsSubmitted = materialsSubmitted;
    }

    public boolean isTrainingActive() {
        return trainingActive;
    }

    public String getTrainingMobUuid() {
        return trainingMobUuid;
    }

    public boolean isTrainingCleared() {
        return trainingCleared;
    }

    public void startTraining(String mobUuid) {
        this.trainingActive = true;
        this.trainingMobUuid = mobUuid == null ? "" : mobUuid;
        this.trainingCleared = false;
    }

    public void stopTraining() {
        this.trainingActive = false;
        this.trainingMobUuid = "";
    }

    public void markTrainingCleared() {
        this.trainingActive = false;
        this.trainingMobUuid = "";
        this.trainingCleared = true;
    }

    public void copyFrom(ClassQuestContainer other) {
        this.advancementStage = other.getAdvancementStage();
        this.activeAdvancementQuest = other.getActiveAdvancementQuest();
        this.kills = other.kills;
        this.secondaryProgress = other.secondaryProgress;
        this.materialsSubmitted = other.materialsSubmitted;
        this.trainingActive = other.trainingActive;
        this.trainingMobUuid = other.trainingMobUuid;
        this.trainingCleared = other.trainingCleared;
        this.advancementTier = other.getAdvancementTier();
        this.accumulatedGrowthLevel = other.accumulatedGrowthLevel;
        this.firstJobSupplyFlow = other.firstJobSupplyFlow;
        this.secondJobSupplyFlow = other.secondJobSupplyFlow;
        this.thirdJobSupplyFlow = other.thirdJobSupplyFlow;
    }

    private static PlayerClass normalizeProgressionValue(PlayerClass value) {
        return value == null ? PlayerClass.NONE : value;
    }

    private static String sanitizeFlow(String flowId) {
        return flowId == null ? "" : flowId.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
