package com.yichede.yichederrpg.alchemy;

import net.minecraft.ChatFormatting;

public enum AlchemyFurnaceTier {
    ROUGH("rough_alchemy_furnace", "\u7c97\u88fd\u4e39\u7210", AlchemyPillTier.LOW, 4, 1, 1.00D, 0.00D, 0.22D, false),
    BRONZE("bronze_alchemy_furnace", "\u9752\u9285\u4e39\u7210", AlchemyPillTier.MID, 6, 2, 1.12D, 0.06D, 0.16D, false),
    BLACK_IRON("black_iron_alchemy_furnace", "\u7384\u9435\u4e39\u7210", AlchemyPillTier.HIGH, 8, 3, 1.25D, 0.12D, 0.11D, false),
    SPIRIT("spirit_alchemy_furnace", "\u9748\u7d0b\u4e39\u7210", AlchemyPillTier.HIGH, 10, 4, 1.40D, 0.18D, 0.07D, false),
    HEAVENLY("heavenly_alchemy_furnace", "\u5929\u54c1\u4e39\u7210", AlchemyPillTier.LEGENDARY, 12, 5, 1.60D, 0.26D, 0.04D, false),
    CHAOS("chaos_alchemy_furnace", "\u6df7\u6c8c\u4e39\u7210", AlchemyPillTier.LEGENDARY, 16, 6, 2.00D, 0.40D, 0.00D, true);

    private final String id;
    private final String displayName;
    private final AlchemyPillTier maxPillTier;
    private final int ingredientSlots;
    private final int optionalSlots;
    private final double speedMultiplier;
    private final double qualityBonus;
    private final double failureChance;
    private final boolean indestructible;

    AlchemyFurnaceTier(String id, String displayName, AlchemyPillTier maxPillTier,
                       int ingredientSlots, int optionalSlots, double speedMultiplier,
                       double qualityBonus, double failureChance, boolean indestructible) {
        this.id = id;
        this.displayName = displayName;
        this.maxPillTier = maxPillTier;
        this.ingredientSlots = ingredientSlots;
        this.optionalSlots = optionalSlots;
        this.speedMultiplier = speedMultiplier;
        this.qualityBonus = qualityBonus;
        this.failureChance = failureChance;
        this.indestructible = indestructible;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public AlchemyPillTier maxPillTier() {
        return maxPillTier;
    }

    public int ingredientSlots() {
        return ingredientSlots;
    }

    public int optionalSlots() {
        return optionalSlots;
    }

    public double speedMultiplier() {
        return speedMultiplier;
    }

    public double qualityBonus() {
        return qualityBonus;
    }

    public double failureChance() {
        return failureChance;
    }

    public boolean indestructible() {
        return indestructible;
    }

    public boolean supports(AlchemyPillType type) {
        return type.tier().ordinal() <= maxPillTier.ordinal();
    }

    public ChatFormatting color() {
        return switch (this) {
            case ROUGH -> ChatFormatting.GRAY;
            case BRONZE -> ChatFormatting.GOLD;
            case BLACK_IRON -> ChatFormatting.DARK_GRAY;
            case SPIRIT -> ChatFormatting.AQUA;
            case HEAVENLY -> ChatFormatting.LIGHT_PURPLE;
            case CHAOS -> ChatFormatting.DARK_PURPLE;
        };
    }
}
