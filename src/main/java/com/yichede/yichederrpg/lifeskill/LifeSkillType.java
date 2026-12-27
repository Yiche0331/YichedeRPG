package com.yichede.yichederrpg.lifeskill;

public enum LifeSkillType {
    FISHING("fishing", "釣魚"),
    LOGGING("logging", "伐木"),
    MINING("mining", "採礦"),
    FARMING("farming", "耕作");

    private final String id;
    private final String displayName;

    LifeSkillType(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }
}
