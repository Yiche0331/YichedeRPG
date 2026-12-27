package com.yichede.yichederrpg.api;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public enum Rarity {
    COMMON("common", "普通", ChatFormatting.WHITE, 1.0),
    UNCOMMON("uncommon", "優秀", ChatFormatting.GREEN, 1.1),
    RARE("rare", "稀有", ChatFormatting.BLUE, 1.25),
    EPIC("epic", "史詩", ChatFormatting.DARK_PURPLE, 1.5),
    LEGENDARY("legendary", "傳說", ChatFormatting.GOLD, 2.0);

    private final String key;
    private final String displayName;
    private final ChatFormatting color;
    private final double strengthMultiplier;

    Rarity(String key, String displayName, ChatFormatting color, double strengthMultiplier) {
        this.key = key;
        this.displayName = displayName;
        this.color = color;
        this.strengthMultiplier = strengthMultiplier;
    }

    public String getTranslationKey() {
        return "rarity.yichederrpg." + key;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public double getStrengthMultiplier() {
        return strengthMultiplier;
    }

    public Component getDisplayComponent() {
        return Component.translatable(getTranslationKey()).withStyle(color);
    }

    public Style getStyle() {
        return Style.EMPTY.withColor(color);
    }

    public double getMonsterHealthMultiplier() {
        return switch (this) {
            case COMMON -> 1.0;
            case UNCOMMON -> 1.5;
            case RARE -> 2.0;
            case EPIC -> 4.0;
            case LEGENDARY -> 6.0;
        };
    }

    public double getMonsterDamageMultiplier() {
        return switch (this) {
            case COMMON -> 1.0;
            case UNCOMMON -> 1.25;
            case RARE -> 1.6;
            case EPIC -> 2.2;
            case LEGENDARY -> 3.0;
        };
    }

    public float getMonsterSizeMultiplier() {
        return switch (this) {
            case COMMON, UNCOMMON -> 1.0f;
            case RARE -> 1.2f;
            case EPIC -> 1.4f;
            case LEGENDARY -> 1.6f;
        };
    }

    public double getMonsterDefenseMultiplier() {
        return switch (this) {
            case COMMON -> 1.0;
            case UNCOMMON -> 1.15;
            case RARE -> 1.35;
            case EPIC -> 1.65;
            case LEGENDARY -> 2.0;
        };
    }

    public double getLootMultiplier() {
        return switch (this) {
            case COMMON -> 1.0;
            case UNCOMMON -> 2.0;
            case RARE -> 3.0;
            case EPIC -> 5.0;
            case LEGENDARY -> 8.0;
        };
    }

    public double getExpMultiplier() {
        return switch (this) {
            case COMMON -> 1.0;
            case UNCOMMON -> 1.6;
            case RARE -> 2.5;
            case EPIC -> 4.8;
            case LEGENDARY -> 7.5;
        };
    }

    @Deprecated
    public int[] getAffixCountRange() {
        return switch (this) {
            case COMMON -> new int[]{0, 1};
            case UNCOMMON, RARE -> new int[]{1, 2};
            case EPIC -> new int[]{2, 3};
            case LEGENDARY -> new int[]{2, 4};
        };
    }

    public int[] getPrefixRange() {
        return switch (this) {
            case COMMON, UNCOMMON -> new int[]{0, 1};
            case RARE, EPIC -> new int[]{1, 2};
            case LEGENDARY -> new int[]{1, 3};
        };
    }

    public int[] getSuffixRange() {
        return switch (this) {
            case COMMON -> new int[]{0, 1};
            case UNCOMMON, RARE -> new int[]{1, 2};
            case EPIC, LEGENDARY -> new int[]{2, 3};
        };
    }

    public static Rarity fromIndex(int index) {
        if (index < 0 || index >= values().length) {
            return COMMON;
        }
        return values()[index];
    }
}
