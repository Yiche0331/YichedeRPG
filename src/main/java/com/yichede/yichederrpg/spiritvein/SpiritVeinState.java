package com.yichede.yichederrpg.spiritvein;

import net.minecraft.ChatFormatting;

public enum SpiritVeinState {
    NORMAL("穩定", ChatFormatting.GREEN),
    WEAK("衰弱", ChatFormatting.YELLOW),
    EXHAUSTED("枯竭", ChatFormatting.RED);

    private final String displayName;
    private final ChatFormatting color;

    SpiritVeinState(String displayName, ChatFormatting color) {
        this.displayName = displayName;
        this.color = color;
    }

    public static SpiritVeinState fromRatio(double ratio) {
        if (ratio <= 0.05D) {
            return EXHAUSTED;
        }
        if (ratio <= 0.20D) {
            return WEAK;
        }
        return NORMAL;
    }

    public String displayName() {
        return displayName;
    }

    public ChatFormatting color() {
        return color;
    }
}
