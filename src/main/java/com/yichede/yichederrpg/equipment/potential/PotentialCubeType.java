package com.yichede.yichederrpg.equipment.potential;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public enum PotentialCubeType {
    BASIC(1, 0.08, "basic"),
    ADVANCED(2, 0.12, "advanced"),
    RADIANT(3, 0.16, "radiant");

    private final int maxTier;
    private final double tierUpChance;
    private final String key;

    PotentialCubeType(int maxTier, double tierUpChance, String key) {
        this.maxTier = maxTier;
        this.tierUpChance = tierUpChance;
        this.key = key;
    }

    public int maxTier() {
        return maxTier;
    }

    public double tierUpChance() {
        return tierUpChance;
    }

    public String key() {
        return key;
    }

    public Component displayName() {
        return Component.translatable("potential_cube.yichederrpg." + key);
    }

    public ChatFormatting color() {
        return switch (this) {
            case BASIC -> ChatFormatting.BLUE;
            case ADVANCED -> ChatFormatting.DARK_PURPLE;
            case RADIANT -> ChatFormatting.GOLD;
        };
    }
}
