package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.job.PlayerClass;
import net.minecraft.world.item.equipment.ArmorType;

public enum FirstJobArmorSeries {
    WARRIOR_T1(PlayerClass.WARRIOR, 1, 20, "warrior_warpattern", EquipmentSetHelper.SetMaterial.IRON),
    WARRIOR_T2(PlayerClass.WARRIOR, 21, 40, "warrior_darkiron", EquipmentSetHelper.SetMaterial.IRON),
    WARRIOR_T3(PlayerClass.WARRIOR, 41, 60, "warrior_redsteel", EquipmentSetHelper.SetMaterial.GOLDEN),
    WARRIOR_T4(PlayerClass.WARRIOR, 61, 80, "warrior_dragonbone", EquipmentSetHelper.SetMaterial.DIAMOND),
    WARRIOR_T5(PlayerClass.WARRIOR, 81, 100, "warrior_heavenly", EquipmentSetHelper.SetMaterial.NETHERITE),

    ASSASSIN_T1(PlayerClass.ASSASSIN, 1, 20, "assassin_shadow", EquipmentSetHelper.SetMaterial.IRON),
    ASSASSIN_T2(PlayerClass.ASSASSIN, 21, 40, "assassin_nightwalker", EquipmentSetHelper.SetMaterial.IRON),
    ASSASSIN_T3(PlayerClass.ASSASSIN, 41, 60, "assassin_bloodshadow", EquipmentSetHelper.SetMaterial.GOLDEN),
    ASSASSIN_T4(PlayerClass.ASSASSIN, 61, 80, "assassin_ghostblade", EquipmentSetHelper.SetMaterial.DIAMOND),
    ASSASSIN_T5(PlayerClass.ASSASSIN, 81, 100, "assassin_voidshadow", EquipmentSetHelper.SetMaterial.NETHERITE),

    HUNTER_T1(PlayerClass.HUNTER, 1, 20, "hunter_tracker", EquipmentSetHelper.SetMaterial.IRON),
    HUNTER_T2(PlayerClass.HUNTER, 21, 40, "hunter_windfeather", EquipmentSetHelper.SetMaterial.IRON),
    HUNTER_T3(PlayerClass.HUNTER, 41, 60, "hunter_thunderfeather", EquipmentSetHelper.SetMaterial.GOLDEN),
    HUNTER_T4(PlayerClass.HUNTER, 61, 80, "hunter_eagleeye", EquipmentSetHelper.SetMaterial.DIAMOND),
    HUNTER_T5(PlayerClass.HUNTER, 81, 100, "hunter_starfall", EquipmentSetHelper.SetMaterial.NETHERITE),

    SPIRIT_GUNNER_T1(PlayerClass.SPIRIT_GUNNER, 1, 20, "spirit_gunner_copperbore", EquipmentSetHelper.SetMaterial.IRON),
    SPIRIT_GUNNER_T2(PlayerClass.SPIRIT_GUNNER, 21, 40, "spirit_gunner_silverbarrel", EquipmentSetHelper.SetMaterial.IRON),
    SPIRIT_GUNNER_T3(PlayerClass.SPIRIT_GUNNER, 41, 60, "spirit_gunner_thunderchamber", EquipmentSetHelper.SetMaterial.GOLDEN),
    SPIRIT_GUNNER_T4(PlayerClass.SPIRIT_GUNNER, 61, 80, "spirit_gunner_starcaliber", EquipmentSetHelper.SetMaterial.DIAMOND),
    SPIRIT_GUNNER_T5(PlayerClass.SPIRIT_GUNNER, 81, 100, "spirit_gunner_heavenpiercer", EquipmentSetHelper.SetMaterial.NETHERITE),

    MAGE_T1(PlayerClass.MAGE, 1, 20, "mage_apprentice", EquipmentSetHelper.SetMaterial.IRON),
    MAGE_T2(PlayerClass.MAGE, 21, 40, "mage_starweave", EquipmentSetHelper.SetMaterial.IRON),
    MAGE_T3(PlayerClass.MAGE, 41, 60, "mage_moonlight", EquipmentSetHelper.SetMaterial.GOLDEN),
    MAGE_T4(PlayerClass.MAGE, 61, 80, "mage_spiritweave", EquipmentSetHelper.SetMaterial.DIAMOND),
    MAGE_T5(PlayerClass.MAGE, 81, 100, "mage_heavenbook", EquipmentSetHelper.SetMaterial.NETHERITE),

    SWORD_GUARD_BASE(PlayerClass.SWORD_GUARD, 1, 100, "sword_guard_oathsteel",
            EquipmentSetHelper.SetMaterial.DIAMOND, "second_job_sword_guard_oathsteel"),
    SHADOW_BLADE_BASE(PlayerClass.SHADOW_BLADE, 1, 100, "shadow_blade_moonveil",
            EquipmentSetHelper.SetMaterial.DIAMOND, "second_job_shadow_blade_moonveil"),
    RANGER_BASE(PlayerClass.RANGER, 1, 100, "ranger_stormfeather",
            EquipmentSetHelper.SetMaterial.DIAMOND, "second_job_ranger_stormfeather"),
    SPIRIT_BULLET_EXPERT_BASE(PlayerClass.SPIRIT_BULLET_EXPERT, 1, 100, "spirit_bullet_expert_arcbarrel",
            EquipmentSetHelper.SetMaterial.DIAMOND, "second_job_spirit_bullet_expert_arcbarrel"),
    ARCANIST_BASE(PlayerClass.ARCANIST, 1, 100, "arcanist_runeweave",
            EquipmentSetHelper.SetMaterial.DIAMOND, "second_job_arcanist_runeweave"),

    SWORD_SAINT_BASE(PlayerClass.SWORD_SAINT, 1, 100, "sword_saint_celestial",
            EquipmentSetHelper.SetMaterial.NETHERITE, "third_job_sword_saint_celestial"),
    SHADOW_DANCER_BASE(PlayerClass.SHADOW_DANCER, 1, 100, "shadow_dancer_eclipse",
            EquipmentSetHelper.SetMaterial.NETHERITE, "third_job_shadow_dancer_eclipse"),
    WIND_MARKSMAN_BASE(PlayerClass.WIND_MARKSMAN, 1, 100, "wind_marksman_skyreign",
            EquipmentSetHelper.SetMaterial.NETHERITE, "third_job_wind_marksman_skyreign"),
    SPIRIT_GUN_JUDICATOR_BASE(PlayerClass.SPIRIT_GUN_JUDICATOR, 1, 100, "spirit_gun_judicator_starcore",
            EquipmentSetHelper.SetMaterial.NETHERITE, "third_job_spirit_gun_judicator_starcore"),
    ARCHMAGE_BASE(PlayerClass.ARCHMAGE, 1, 100, "archmage_astral",
            EquipmentSetHelper.SetMaterial.NETHERITE, "third_job_archmage_astral");

    private final PlayerClass playerClass;
    private final int minLevel;
    private final int maxLevel;
    private final String id;
    private final EquipmentSetHelper.SetMaterial setMaterial;
    private final String itemIdPrefix;

    FirstJobArmorSeries(PlayerClass playerClass, int minLevel, int maxLevel, String id,
                        EquipmentSetHelper.SetMaterial setMaterial) {
        this(playerClass, minLevel, maxLevel, id, setMaterial, "first_job_" + id);
    }

    FirstJobArmorSeries(PlayerClass playerClass, int minLevel, int maxLevel, String id,
                        EquipmentSetHelper.SetMaterial setMaterial, String itemIdPrefix) {
        this.playerClass = playerClass;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.id = id;
        this.setMaterial = setMaterial;
        this.itemIdPrefix = itemIdPrefix;
    }

    public PlayerClass playerClass() {
        return playerClass;
    }

    public int minLevel() {
        return minLevel;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public int jobTier() {
        return playerClass.tier();
    }

    public String id() {
        return id;
    }

    public EquipmentSetHelper.SetMaterial setMaterial() {
        return setMaterial;
    }

    public String itemIdPrefix() {
        return itemIdPrefix;
    }

    public String itemId(ArmorType type) {
        return itemIdPrefix() + "_" + typeId(type);
    }

    public String translationKey() {
        return jobTier() <= EquipmentProgression.FIRST_JOB_TIER
                ? "first_job_series.yichederrpg." + id
                : "job_armor_series.yichederrpg." + id;
    }

    public String partTranslationKey(ArmorType type) {
        return "first_job_part.yichederrpg." + playerClass.baseClass().id() + "." + typeId(type);
    }

    public static FirstJobArmorSeries forClassAndLevel(PlayerClass playerClass, int localLevel) {
        PlayerClass safeClass = playerClass == null ? PlayerClass.NONE : playerClass;
        int level = Math.max(1, Math.min(EquipmentProgression.LEVELS_PER_TIER, localLevel));
        for (FirstJobArmorSeries series : values()) {
            if (series.playerClass == safeClass && level >= series.minLevel && level <= series.maxLevel) {
                return series;
            }
        }
        return null;
    }

    public static String typeId(ArmorType type) {
        return switch (type) {
            case HELMET -> "helmet";
            case CHESTPLATE -> "chestplate";
            case LEGGINGS -> "leggings";
            case BOOTS -> "boots";
            default -> "armor";
        };
    }
}
