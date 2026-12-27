package com.yichede.yichederrpg.alchemy;

import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemStack;

public final class AlchemyQuality {
    public static final int MORTAL = 0;
    public static final int GOOD = 1;
    public static final int SUPERIOR = 2;
    public static final int PEERLESS = 3;
    public static final int MAX_PATTERN = 9;

    private AlchemyQuality() {
    }

    public static int quality(ItemStack stack) {
        return clamp(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.ALCHEMY_QUALITY, MORTAL), MORTAL, PEERLESS);
    }

    public static int pattern(ItemStack stack) {
        return clamp(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.ALCHEMY_PATTERN, 0), 0, MAX_PATTERN);
    }

    public static double multiplier(ItemStack stack) {
        int pattern = pattern(stack);
        if (pattern > 0) {
            return 1.5D + pattern * 0.10D;
        }
        return switch (quality(stack)) {
            case GOOD -> 1.15D;
            case SUPERIOR -> 1.30D;
            case PEERLESS -> 1.50D;
            default -> 1.00D;
        };
    }

    public static String displayName(ItemStack stack) {
        int pattern = pattern(stack);
        if (pattern > 0) {
            return pattern + "紋";
        }
        return switch (quality(stack)) {
            case GOOD -> "良品";
            case SUPERIOR -> "上品";
            case PEERLESS -> "極品";
            default -> "凡品";
        };
    }

    public static ChatFormatting color(ItemStack stack) {
        int pattern = pattern(stack);
        if (pattern >= 7) {
            return ChatFormatting.GOLD;
        }
        if (pattern > 0) {
            return ChatFormatting.LIGHT_PURPLE;
        }
        return switch (quality(stack)) {
            case GOOD -> ChatFormatting.GREEN;
            case SUPERIOR -> ChatFormatting.AQUA;
            case PEERLESS -> ChatFormatting.YELLOW;
            default -> ChatFormatting.WHITE;
        };
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
