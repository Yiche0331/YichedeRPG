package com.yichede.yichederrpg.dungeon;

public enum DungeonDifficulty {
    NORMAL("normal", "普通", 1.0, 1.0, 1.0, "標準難度"),
    HARD("hard", "困難", 1.25, 1.5, 1.15, "建議準備完善後挑戰"),
    NIGHTMARE("nightmare", "夢魘", 1.5, 2.0, 1.3, "高風險高獎勵");

    private final String id;
    private final String displayName;
    private final double expMultiplier;
    private final double lootMultiplier;
    private final double mobDensity;
    private final String recommendation;

    DungeonDifficulty(String id, String displayName, double expMultiplier,
                      double lootMultiplier, double mobDensity, String recommendation) {
        this.id = id;
        this.displayName = displayName;
        this.expMultiplier = expMultiplier;
        this.lootMultiplier = lootMultiplier;
        this.mobDensity = mobDensity;
        this.recommendation = recommendation;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getExpMultiplier() {
        return expMultiplier;
    }

    public double getLootMultiplier() {
        return lootMultiplier;
    }

    public double getMobDensity() {
        return mobDensity;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public String getRiskLevel() {
        return switch (this) {
            case NORMAL -> "低風險";
            case HARD -> "中風險";
            case NIGHTMARE -> "高風險";
        };
    }

    public static DungeonDifficulty fromId(String id) {
        for (DungeonDifficulty diff : values()) {
            if (diff.id.equalsIgnoreCase(id)) {
                return diff;
            }
        }
        return NORMAL;
    }

    public static String getLevelStatus(int playerLevel, int baseLevel) {
        if (playerLevel < baseLevel - 10) {
            return "極度危險（等級過低）";
        } else if (playerLevel < baseLevel) {
            return "危險（偏低）";
        } else if (playerLevel < baseLevel + 10) {
            return "適中";
        } else {
            return "輕鬆";
        }
    }
}
