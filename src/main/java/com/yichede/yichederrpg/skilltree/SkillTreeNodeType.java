package com.yichede.yichederrpg.skilltree;

public enum SkillTreeNodeType {
    POWER("power", 5),
    COOLDOWN("cooldown", 3),
    COST("cost", 3);

    private final String id;
    private final int maxRank;

    SkillTreeNodeType(String id, int maxRank) {
        this.id = id;
        this.maxRank = maxRank;
    }

    public String id() {
        return id;
    }

    public int maxRank() {
        return maxRank;
    }

    public String translationKey() {
        return "screen.yichederrpg.skill_tree.node." + id;
    }

    public static SkillTreeNodeType fromId(String id) {
        for (SkillTreeNodeType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return POWER;
    }
}
