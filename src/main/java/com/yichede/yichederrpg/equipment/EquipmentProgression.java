package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.item.RiftHunterBowItem;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class EquipmentProgression {
    public static final int LEVELS_PER_TIER = 100;
    public static final int NOVICE_TIER = 0;
    public static final int FIRST_ADVANCEMENT_TIER = 1;
    public static final int SECOND_ADVANCEMENT_TIER = 2;
    public static final int THIRD_ADVANCEMENT_TIER = 3;
    // Equipment hundred-level bands are not character Life Ranks.
    public static final int MAX_ADVANCEMENT_TIER = 4;
    @Deprecated(forRemoval = false)
    public static final int FIRST_JOB_TIER = FIRST_ADVANCEMENT_TIER;
    @Deprecated(forRemoval = false)
    public static final int SECOND_JOB_TIER = SECOND_ADVANCEMENT_TIER;
    @Deprecated(forRemoval = false)
    public static final int THIRD_JOB_TIER = THIRD_ADVANCEMENT_TIER;
    @Deprecated(forRemoval = false)
    public static final int MAX_JOB_TIER = MAX_ADVANCEMENT_TIER;

    private static final String CLASS_STARTER_PREFIX = "class_starter_";
    private static final String CLASS_STARTER_SUFFIX = "_starter";
    private static final String LEGACY_FIRST_JOB_STARTER_PREFIX = "first_job_";
    private static final String LEGACY_FIRST_JOB_STARTER_SUFFIX = "_starter";

    private EquipmentProgression() {
    }

    public static int getTier(ItemStack stack) {
        int storedTier = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.EQUIPMENT_TIER, NOVICE_TIER);
        if (storedTier > NOVICE_TIER) {
            return storedTier;
        }
        if (!RiftGuardianWeaponHelper.getWeaponId(stack).isBlank() || stack.getItem() instanceof RiftHunterBowItem) {
            return FIRST_ADVANCEMENT_TIER;
        }
        return NOVICE_TIER;
    }

    public static void setTier(ItemStack stack, int tier) {
        RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_TIER, Math.max(NOVICE_TIER, Math.min(MAX_JOB_TIER, tier)));
    }

    public static String firstJobStarterSetId(PlayerClass playerClass) {
        return classStarterSetId(playerClass);
    }

    public static String classStarterSetId(PlayerClass playerClass) {
        PlayerClass safeClass = playerClass == null ? PlayerClass.NONE : playerClass;
        int tier = Math.max(FIRST_ADVANCEMENT_TIER, safeClass.tier());
        return CLASS_STARTER_PREFIX + tier + "_" + safeClass.id() + CLASS_STARTER_SUFFIX;
    }

    public static boolean isFirstJobStarterSetId(String setId) {
        return isClassStarterSetId(setId) || isLegacyFirstJobStarterSetId(setId);
    }

    public static boolean isClassStarterSetId(String setId) {
        return setId != null
                && setId.startsWith(CLASS_STARTER_PREFIX)
                && setId.endsWith(CLASS_STARTER_SUFFIX);
    }

    private static boolean isLegacyFirstJobStarterSetId(String setId) {
        return setId != null
                && setId.startsWith(LEGACY_FIRST_JOB_STARTER_PREFIX)
                && setId.endsWith(LEGACY_FIRST_JOB_STARTER_SUFFIX);
    }

    public static PlayerClass firstJobStarterClass(String setId) {
        return classStarterClass(setId);
    }

    public static PlayerClass classStarterClass(String setId) {
        if (isClassStarterSetId(setId)) {
            String value = setId.substring(CLASS_STARTER_PREFIX.length(), setId.length() - CLASS_STARTER_SUFFIX.length());
            int split = value.indexOf('_');
            if (split >= 0) {
                value = value.substring(split + 1);
            }
            return PlayerClass.fromId(value);
        }
        if (!isLegacyFirstJobStarterSetId(setId)) {
            return PlayerClass.NONE;
        }
        String classId = setId.substring(
                LEGACY_FIRST_JOB_STARTER_PREFIX.length(),
                setId.length() - LEGACY_FIRST_JOB_STARTER_SUFFIX.length()
        );
        return PlayerClass.fromId(classId);
    }

    public static int classStarterTier(String setId) {
        if (isClassStarterSetId(setId)) {
            String value = setId.substring(CLASS_STARTER_PREFIX.length(), setId.length() - CLASS_STARTER_SUFFIX.length());
            int split = value.indexOf('_');
            if (split > 0) {
                try {
                    return Math.max(FIRST_ADVANCEMENT_TIER, Math.min(MAX_ADVANCEMENT_TIER, Integer.parseInt(value.substring(0, split))));
                } catch (NumberFormatException ignored) {
                    return Math.max(FIRST_ADVANCEMENT_TIER, classStarterClass(setId).tier());
                }
            }
        }
        return Math.max(FIRST_ADVANCEMENT_TIER, classStarterClass(setId).tier());
    }

    public static int tierForTotalLevel(int totalLevel) {
        return Math.max(NOVICE_TIER, Math.min(MAX_JOB_TIER, (Math.max(1, totalLevel) - 1) / LEVELS_PER_TIER));
    }

    public static int localLevel(int totalLevel) {
        return ((Math.clamp(totalLevel, 1, com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL) - 1) % LEVELS_PER_TIER) + 1;
    }

    public static int totalGrowthRequirement(ItemStack stack, int localLevel) {
        int tier = getTier(stack);
        int safeLocalLevel = Math.max(1, Math.min(LEVELS_PER_TIER, localLevel));
        return tierBaseGrowthLevel(tier) + safeLocalLevel;
    }

    public static int tierBaseGrowthLevel(int tier) {
        return Math.clamp(tier, NOVICE_TIER, MAX_ADVANCEMENT_TIER) * LEVELS_PER_TIER;
    }

    public static Component stageName(int tier) {
        return switch (tier) {
            case NOVICE_TIER -> Component.translatable("equipment_stage.yichederrpg.novice");
            case FIRST_ADVANCEMENT_TIER -> Component.translatable("equipment_stage.yichederrpg.first_advancement");
            case SECOND_ADVANCEMENT_TIER -> Component.translatable("equipment_stage.yichederrpg.second_advancement");
            case THIRD_ADVANCEMENT_TIER -> Component.translatable("equipment_stage.yichederrpg.third_advancement");
            default -> Component.translatable("equipment_stage.yichederrpg.stage_number", tier);
        };
    }

    public static Component formatEquipmentRequirement(ItemStack stack, int localLevel) {
        return Component.literal("Lv." + totalGrowthRequirement(stack, localLevel));
    }

    public static Component formatMonsterLevel(int totalLevel) {
        return Component.literal("Lv." + Math.max(1, totalLevel));
    }
}
