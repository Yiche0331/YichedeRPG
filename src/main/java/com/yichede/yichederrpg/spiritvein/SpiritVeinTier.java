package com.yichede.yichederrpg.spiritvein;

import net.minecraft.ChatFormatting;
import net.minecraft.util.RandomSource;

public enum SpiritVeinTier {
    LOW("low", "下品靈脈", 6_000, 60, 60, 35, ChatFormatting.GREEN),
    MID("mid", "中品靈脈", 12_000, 120, 80, 30, ChatFormatting.AQUA),
    HIGH("high", "上品靈脈", 24_000, 220, 100, 20, ChatFormatting.LIGHT_PURPLE),
    PEAK("peak", "極品靈脈", 42_000, 380, 120, 10, ChatFormatting.GOLD),
    HEAVENLY("heavenly", "天品靈脈", 80_000, 650, 160, 5, ChatFormatting.RED);

    private static final int TOTAL_WEIGHT = java.util.Arrays.stream(values())
            .mapToInt(SpiritVeinTier::weight)
            .sum();

    private final String id;
    private final String displayName;
    private final int maxAura;
    private final int regenPerMinute;
    private final int influenceRadius;
    private final int weight;
    private final ChatFormatting color;

    SpiritVeinTier(String id, String displayName, int maxAura, int regenPerMinute, int influenceRadius, int weight, ChatFormatting color) {
        this.id = id;
        this.displayName = displayName;
        this.maxAura = maxAura;
        this.regenPerMinute = regenPerMinute;
        this.influenceRadius = influenceRadius;
        this.weight = weight;
        this.color = color;
    }

    public static SpiritVeinTier byId(String id) {
        for (SpiritVeinTier tier : values()) {
            if (tier.id.equals(id)) {
                return tier;
            }
        }
        return LOW;
    }

    public static SpiritVeinTier roll(RandomSource random) {
        int roll = random.nextInt(TOTAL_WEIGHT);
        for (SpiritVeinTier tier : values()) {
            roll -= tier.weight;
            if (roll < 0) {
                return tier;
            }
        }
        return LOW;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public int maxAura() {
        return maxAura;
    }

    public int regenPerMinute() {
        return regenPerMinute;
    }

    public int influenceRadius() {
        return influenceRadius;
    }

    public int weight() {
        return weight;
    }

    public ChatFormatting color() {
        return color;
    }
}
