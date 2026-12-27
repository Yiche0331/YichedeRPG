package com.yichede.yichederrpg.alchemy;

import java.util.Arrays;
import java.util.Optional;

public enum AlchemyPillType {
    REJUVENATION("rejuvenation_pill", "回春丹", AlchemyPillTier.LOW, AlchemyPillCategory.RECOVERY,
            5 * 20, 0, false, "恢復生命。"),
    MANA_RETURN("mana_return_pill", "回靈丹", AlchemyPillTier.LOW, AlchemyPillCategory.RECOVERY,
            5 * 20, 0, false, "恢復魔力。"),
    VIGOR_RETURN("vigor_return_pill", "回氣丹", AlchemyPillTier.LOW, AlchemyPillCategory.RECOVERY,
            5 * 20, 0, false, "恢復耐力。"),
    CLEANSING("cleansing_pill", "清毒丹", AlchemyPillTier.LOW, AlchemyPillCategory.CLEANSE,
            5 * 20, 30 * 20, true, "清除並短暫抵禦毒與衰弱類負面狀態。"),
    SPIRIT_GATHERING("spirit_gathering_pill", "聚靈丹", AlchemyPillTier.MID, AlchemyPillCategory.EXPERIENCE,
            0, 10 * 60 * 20, false, "提升取得經驗。"),
    MIND_FOCUS("mind_focus_pill", "凝神丹", AlchemyPillTier.MID, AlchemyPillCategory.BUFF,
            60 * 20, 10 * 60 * 20, false, "提升技能熟練累積。"),
    BODY_TEMPERING("body_tempering_pill", "淬體丹", AlchemyPillTier.MID, AlchemyPillCategory.BUFF,
            60 * 20, 3 * 60 * 20, false, "提升生命與防禦。"),
    GALE("gale_pill", "疾風丹", AlchemyPillTier.MID, AlchemyPillCategory.BUFF,
            60 * 20, 2 * 60 * 20, false, "提升移動與攻擊速度。"),
    FIRE_WARD("fire_ward_pill", "避火丹", AlchemyPillTier.MID, AlchemyPillCategory.SURVIVAL,
            5 * 60 * 20, 3 * 60 * 20, true, "抵禦環境火焰與岩漿傷害。"),
    WATER_WARD("water_ward_pill", "避水丹", AlchemyPillTier.MID, AlchemyPillCategory.SURVIVAL,
            5 * 60 * 20, 3 * 60 * 20, true, "在水中不消耗氧氣並改善行動。"),
    BARRIER_BREAKING("barrier_breaking_pill", "破障丹", AlchemyPillTier.HIGH, AlchemyPillCategory.BUFF,
            60 * 20, 3 * 60 * 20, false, "提升物理與魔法穿透。"),
    MERIDIAN_GUARD("meridian_guard_pill", "護脈丹", AlchemyPillTier.HIGH, AlchemyPillCategory.BUFF,
            60 * 20, 3 * 60 * 20, false, "降低技能魔力與耐力消耗。"),
    MYSTIC_ORIGIN("mystic_origin_pill", "玄元丹", AlchemyPillTier.HIGH, AlchemyPillCategory.BUFF,
            60 * 20, 2 * 60 * 20, false, "週期恢復生命、魔力與耐力。"),
    NINE_TURN_REVIVAL("nine_turn_revival_pill", "九轉還魂丹", AlchemyPillTier.LEGENDARY, AlchemyPillCategory.LIFE_SAVING,
            15 * 60 * 20, 10 * 60 * 20, false, "期間抵擋一次致命傷害。");

    private final String id;
    private final String displayName;
    private final AlchemyPillTier tier;
    private final AlchemyPillCategory category;
    private final int cooldownTicks;
    private final int baseDurationTicks;
    private final boolean durationScalesWithQuality;
    private final String shortDescription;

    AlchemyPillType(String id, String displayName, AlchemyPillTier tier, AlchemyPillCategory category,
                    int cooldownTicks, int baseDurationTicks, boolean durationScalesWithQuality,
                    String shortDescription) {
        this.id = id;
        this.displayName = displayName;
        this.tier = tier;
        this.category = category;
        this.cooldownTicks = cooldownTicks;
        this.baseDurationTicks = baseDurationTicks;
        this.durationScalesWithQuality = durationScalesWithQuality;
        this.shortDescription = shortDescription;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public AlchemyPillTier tier() {
        return tier;
    }

    public AlchemyPillCategory category() {
        return category;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public int baseDurationTicks() {
        return baseDurationTicks;
    }

    public boolean hasDuration() {
        return baseDurationTicks > 0;
    }

    public int durationTicks(double qualityMultiplier) {
        if (!hasDuration()) {
            return 0;
        }
        if (!durationScalesWithQuality) {
            return baseDurationTicks;
        }
        return Math.max(1, (int) Math.round(baseDurationTicks * qualityMultiplier));
    }

    public String shortDescription() {
        return shortDescription;
    }

    public String formulaId() {
        return id + "_formula";
    }

    public static Optional<AlchemyPillType> byId(String id) {
        return Arrays.stream(values()).filter(type -> type.id.equals(id)).findFirst();
    }
}
