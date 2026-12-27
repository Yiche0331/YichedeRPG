package com.yichede.yichederrpg.api.refine;

import net.minecraft.ChatFormatting;

public enum RefineStoneType {
    NORMAL("普通精煉石", ChatFormatting.WHITE, 1, 5, 0.0),
    ADVANCED("高級精煉石", ChatFormatting.BLUE, 6, 10, 0.05),
    PREMIUM("極品精煉石", ChatFormatting.DARK_PURPLE, 11, 15, 0.10),
    LEGENDARY("傳說精煉石", ChatFormatting.GOLD, 16, 20, 0.15);
    
    private final String displayName;
    private final ChatFormatting color;
    private final int minLevel;
    private final int maxLevel;
    private final double successBonus;
    
    RefineStoneType(String displayName, ChatFormatting color, int minLevel, int maxLevel, double successBonus) {
        this.displayName = displayName;
        this.color = color;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.successBonus = successBonus;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public ChatFormatting getColor() {
        return color;
    }
    
    public int getMinLevel() {
        return minLevel;
    }
    
    public int getMaxLevel() {
        return maxLevel;
    }
    
    public double getSuccessBonus() {
        return successBonus;
    }
    
    public boolean canRefineToLevel(int targetLevel) {
        return targetLevel >= minLevel && targetLevel <= maxLevel;
    }
    
    public static RefineStoneType getRequiredType(int targetLevel) {
        for (RefineStoneType type : values()) {
            if (type.canRefineToLevel(targetLevel)) {
                return type;
            }
        }
        return LEGENDARY;
    }
}
