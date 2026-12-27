package com.yichede.yichederrpg.alchemy;

import net.minecraft.ChatFormatting;

public enum AlchemyPillTier {
    LOW("低階", ChatFormatting.GREEN, 12),
    MID("中階", ChatFormatting.AQUA, 8),
    HIGH("高階", ChatFormatting.LIGHT_PURPLE, 5),
    LEGENDARY("傳說", ChatFormatting.GOLD, 1);

    private final String displayName;
    private final ChatFormatting color;
    private final int formulaDurability;

    AlchemyPillTier(String displayName, ChatFormatting color, int formulaDurability) {
        this.displayName = displayName;
        this.color = color;
        this.formulaDurability = formulaDurability;
    }

    public String displayName() {
        return displayName;
    }

    public ChatFormatting color() {
        return color;
    }

    public int formulaDurability() {
        return formulaDurability;
    }
}
