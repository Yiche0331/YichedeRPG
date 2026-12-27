package com.yichede.yichederrpg.api.quest;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;

public enum QuestDifficulty implements StringRepresentable {
    EASY("easy", "簡單", ChatFormatting.GREEN, 1.0),
    NORMAL("normal", "中等", ChatFormatting.YELLOW, 1.5),
    HARD("hard", "困難", ChatFormatting.RED, 2.0);

    public static final Codec<QuestDifficulty> CODEC = StringRepresentable.fromEnum(QuestDifficulty::values);

    private final String id;
    private final String displayName;
    private final ChatFormatting color;
    private final double rewardMultiplier;
    
    QuestDifficulty(String id, String displayName, ChatFormatting color, double rewardMultiplier) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.rewardMultiplier = rewardMultiplier;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public ChatFormatting getColor() {
        return color;
    }
    
    public double getRewardMultiplier() {
        return rewardMultiplier;
    }
    
    public int[] getExpRange() {
        return switch (this) {
            case EASY -> new int[]{100, 200};
            case NORMAL -> new int[]{200, 500};
            case HARD -> new int[]{500, 1000};
        };
    }
    
    public double getExtraRewardChance() {
        return switch (this) {
            case EASY -> 0.1;
            case NORMAL -> 0.25;
            case HARD -> 0.5;
        };
    }
}
