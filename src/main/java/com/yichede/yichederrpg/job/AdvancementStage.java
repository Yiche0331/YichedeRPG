package com.yichede.yichederrpg.job;

public enum AdvancementStage {
    NONE(0, 0, PlayerClass.NONE),
    APPRENTICE(1, 0, PlayerClass.APPRENTICE_WARRIOR),
    FIRST(2, 1, PlayerClass.WARRIOR),
    SECOND(3, 2, PlayerClass.SWORD_GUARD),
    THIRD(4, 3, PlayerClass.SWORD_SAINT);

    private final int progressionStage;
    private final int advancementTier;
    private final PlayerClass representativeClass;

    AdvancementStage(int progressionStage, int advancementTier, PlayerClass representativeClass) {
        this.progressionStage = progressionStage;
        this.advancementTier = advancementTier;
        this.representativeClass = representativeClass;
    }

    public int progressionStage() {
        return progressionStage;
    }

    public int advancementTier() {
        return advancementTier;
    }

    public PlayerClass representativeClass() {
        return representativeClass;
    }

    public boolean hasTierAtLeast(int tier) {
        return advancementTier >= Math.max(0, tier);
    }

    public static AdvancementStage fromProgressionValue(PlayerClass playerClass) {
        if (playerClass == null || playerClass == PlayerClass.NONE) {
            return NONE;
        }
        if (playerClass.isThirdJob()) {
            return THIRD;
        }
        if (playerClass.isSecondJob()) {
            return SECOND;
        }
        if (playerClass.isFirstJob()) {
            return FIRST;
        }
        return playerClass.isApprentice() ? APPRENTICE : NONE;
    }

    public static AdvancementStage fromTier(int tier) {
        return switch (Math.max(0, tier)) {
            case 0 -> NONE;
            case 1 -> FIRST;
            case 2 -> SECOND;
            default -> THIRD;
        };
    }

    public static boolean hasTierAtLeast(ClassQuestContainer container, int tier) {
        if (container == null) {
            return false;
        }
        return fromProgressionValue(container.getAdvancementStage()).hasTierAtLeast(tier)
                || fromTier(container.getAdvancementTier()).hasTierAtLeast(tier);
    }
}
