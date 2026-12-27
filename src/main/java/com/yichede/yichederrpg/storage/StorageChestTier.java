package com.yichede.yichederrpg.storage;

import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Locale;
import java.util.function.Supplier;

public enum StorageChestTier {
    QIANKUN_I("qiankun_chest_i", 36),
    QIANKUN_II("qiankun_chest_ii", 45),
    QIANKUN_III("qiankun_chest_iii", 54),
    XUMI_I("xumi_chest_i", 72),
    XUMI_II("xumi_chest_ii", 90),
    XUMI_III("xumi_chest_iii", 108),
    JIEZI("jiezi_chest", 162);

    private final String id;
    private final int slots;

    StorageChestTier(String id, int slots) {
        this.id = id;
        this.slots = slots;
    }

    public String id() {
        return id;
    }

    public int slots() {
        return slots;
    }

    public String translationKey() {
        return "block.yichederrpg." + id;
    }

    public String doubleTranslationKey() {
        return "container.yichederrpg." + id + ".double";
    }

    public StorageChestTier previous() {
        int index = ordinal();
        return index <= 0 ? null : values()[index - 1];
    }

    public StorageChestTier next() {
        int index = ordinal() + 1;
        return index >= values().length ? null : values()[index];
    }

    public Supplier<? extends Block> blockSupplier() {
        return switch (this) {
            case QIANKUN_I -> ModBlocks.QIANKUN_CHEST_I;
            case QIANKUN_II -> ModBlocks.QIANKUN_CHEST_II;
            case QIANKUN_III -> ModBlocks.QIANKUN_CHEST_III;
            case XUMI_I -> ModBlocks.XUMI_CHEST_I;
            case XUMI_II -> ModBlocks.XUMI_CHEST_II;
            case XUMI_III -> ModBlocks.XUMI_CHEST_III;
            case JIEZI -> ModBlocks.JIEZI_CHEST;
        };
    }

    public Supplier<? extends Item> upgradeItemSupplier() {
        return switch (this) {
            case QIANKUN_I -> ModItems.QIANKUN_IMPRINT;
            case QIANKUN_II -> ModItems.QIANKUN_SPIRIT_IMPRINT;
            case QIANKUN_III -> ModItems.QIANKUN_MYSTIC_IMPRINT;
            case XUMI_I -> ModItems.XUMI_CORE;
            case XUMI_II -> ModItems.XUMI_SPIRIT_CORE;
            case XUMI_III -> ModItems.XUMI_MYSTIC_CORE;
            case JIEZI -> ModItems.JIEZI_TRUE_CORE;
        };
    }

    public static StorageChestTier byId(String id) {
        String normalized = id.toLowerCase(Locale.ROOT);
        for (StorageChestTier tier : values()) {
            if (tier.id.equals(normalized)) {
                return tier;
            }
        }
        return null;
    }
}
