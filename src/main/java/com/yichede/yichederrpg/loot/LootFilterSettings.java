package com.yichede.yichederrpg.loot;

import com.yichede.yichederrpg.api.Rarity;

public record LootFilterSettings(
        boolean enabled,
        int minRarity,
        boolean keepMaterials,
        boolean keepTickets,
        boolean keepSkillItems,
        boolean keepFormulas
) {
    public static final int DEFAULT_MIN_RARITY = Rarity.RARE.ordinal();
    public static final LootFilterSettings DEFAULT = new LootFilterSettings(
            false,
            DEFAULT_MIN_RARITY,
            true,
            true,
            true,
            true
    );

    public LootFilterSettings normalize() {
        return new LootFilterSettings(
                enabled,
                clampRarity(minRarity),
                keepMaterials,
                keepTickets,
                keepSkillItems,
                keepFormulas
        );
    }

    public Rarity minRarityValue() {
        return Rarity.fromIndex(clampRarity(minRarity));
    }

    public static int clampRarity(int value) {
        return Math.max(Rarity.COMMON.ordinal(), Math.min(Rarity.LEGENDARY.ordinal(), value));
    }
}
