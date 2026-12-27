package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.LearnedSkill;
import com.yichede.yichederrpg.progression.LifeRank;
import java.util.Map;
import static java.util.Map.entry;

/** Explicit learning gates. Rarity, equipment, class and old advancement lists are not inputs. */
public final class SkillLearningRules {
    private SkillLearningRules() {}
    private static final Map<String, Integer> LEVELS = Map.ofEntries(
            entry("yichederrpg:courage_slash", 1),
            entry("yichederrpg:ground_stomp", 1),
            entry("yichederrpg:stone_throw", 1),
            entry("yichederrpg:mana_bolt", 1),
            entry("yichederrpg:mighty_strike", 1),
            entry("yichederrpg:steady_grip", 5),
            entry("yichederrpg:iron_will", 5),
            entry("yichederrpg:retreat_roll", 8),
            entry("yichederrpg:jump_slash", 8),
            entry("yichederrpg:heal", 10),
            entry("yichederrpg:fireball_spell", 10),
            entry("yichederrpg:charged_shot", 10),
            entry("yichederrpg:health_regen", 15),
            entry("yichederrpg:poison_touch", 15),
            entry("yichederrpg:precision_shot", 15),
            entry("yichederrpg:mana_shield", 20),
            entry("yichederrpg:armor_break", 20),
            entry("yichederrpg:sunder_slash", 20),
            entry("yichederrpg:spirit_round", 20),
            entry("yichederrpg:flame_enchant", 25),
            entry("yichederrpg:combo_master", 25),
            entry("yichederrpg:steady_aim", 25),
            entry("yichederrpg:smoke_bomb", 25),
            entry("yichederrpg:arrow_rain", 30),
            entry("yichederrpg:freeze_spell", 30),
            entry("yichederrpg:binding_trap", 30),
            entry("yichederrpg:overcharged_shot", 30),
            entry("yichederrpg:charge_slash", 30),
            entry("yichederrpg:evasion", 35),
            entry("yichederrpg:thorns", 35),
            entry("yichederrpg:earth_spike", 35),
            entry("yichederrpg:spirit_bullet_sweep", 35),
            entry("yichederrpg:life_steal", 40),
            entry("yichederrpg:frost_aura", 40),
            entry("yichederrpg:bleeding_cut", 40),
            entry("yichederrpg:point_blank_blast", 40),
            entry("yichederrpg:critical_strike", 45),
            entry("yichederrpg:battle_focus", 45),
            entry("yichederrpg:piercing_shot", 50),
            entry("yichederrpg:lightning_spell", 50),
            entry("yichederrpg:shadow_step", 50),
            entry("yichederrpg:ground_cleave", 50),
            entry("yichederrpg:tracking_shot", 60),
            entry("yichederrpg:backstab_mastery", 60),
            entry("yichederrpg:mana_drain", 60),
            entry("yichederrpg:formation_breaker_grenade", 60),
            entry("yichederrpg:dual_wield_combo", 70),
            entry("yichederrpg:sonic_throw", 70),
            entry("yichederrpg:ironwall_stance", 70),
            entry("yichederrpg:experience_master", 70),
            entry("yichederrpg:berserk", 80),
            entry("yichederrpg:assassins_mark", 80),
            entry("yichederrpg:treasure_hunter", 80),
            entry("yichederrpg:explosive_impact", 90),
            entry("yichederrpg:heartpiercer_snipe", 90),
            entry("yichederrpg:sword_flight", 100),
            entry("yichederrpg:wind_wings", 100),
            entry("yichederrpg:spirit_aura_wings", 100),
            entry("yichederrpg:shadow_wings", 100),
            entry("yichederrpg:thunder_wings", 100),
            entry("yichederrpg:whirlwind_slash", 120),
            entry("yichederrpg:battle_cry", 120),
            entry("yichederrpg:tornado_spell", 120),
            entry("yichederrpg:echo_ricochet", 120),
            entry("yichederrpg:execution", 150),
            entry("yichederrpg:execute_slash", 150),
            entry("yichederrpg:startrail_bullet_rain", 150),
            entry("yichederrpg:blizzard_spell", 180),
            entry("yichederrpg:thunder_strike", 180),
            entry("yichederrpg:marksman", 180),
            entry("yichederrpg:indomitable_will", 200),
            entry("yichederrpg:guardian_oath", 200),
            entry("yichederrpg:gale_piercer", 200),
            entry("yichederrpg:falcon_focus", 200),
            entry("yichederrpg:holy_counter", 220),
            entry("yichederrpg:berserker_soul", 220),
            entry("yichederrpg:arcane_lance", 220),
            entry("yichederrpg:titan_breaker", 250),
            entry("yichederrpg:shadow_lotus", 250),
            entry("yichederrpg:mana_barrier", 250),
            entry("yichederrpg:furious_thunder", 280),
            entry("yichederrpg:bullet_storm", 280),
            entry("yichederrpg:meteor_spell", 300),
            entry("yichederrpg:blade_storm", 300),
            entry("yichederrpg:gravity_well", 320),
            entry("yichederrpg:storm_arrow_volley", 320),
            entry("yichederrpg:void_chain_slash", 350),
            entry("yichederrpg:heaven_splitter", 350),
            entry("yichederrpg:starburst_stream", 380),
            entry("yichederrpg:radiant_sword_domain", 400),
            entry("yichederrpg:nightfall_execution", 420),
            entry("yichederrpg:judgment_gun_array", 450)
    );
    public static Map<String, Integer> levels() { return LEVELS; }
    public static boolean defined(String id) { return LEVELS.containsKey(id); }
    public static int level(String id) { return LEVELS.getOrDefault(id, Integer.MAX_VALUE); }
    public static LifeRank rank(String id) {
        int level = level(id);
        LifeRank result = LifeRank.MORTAL;
        for (LifeRank rank : LifeRank.values()) if (level >= rank.firstLevel()) result = rank;
        return result;
    }
    public static boolean eligible(String id, int level, LifeRank completedRank) {
        return defined(id) && completedRank != null && level >= level(id) && completedRank.ordinal() >= rank(id).ordinal();
    }
    public static int bookLimit(Skill skill) {
        // Counters are cumulative across levelUp(); do not sum each intermediate requirement.
        return skill == null ? 0 : skill.getMaxLevel() <= 1 ? 1 : SkillUpgradeRules.booksRequired(skill.getMaxLevel() - 1);
    }
    public enum ReadResult { UNKNOWN, REQUIREMENTS, FINAL_MAX, BOOKS_STORED, LEARN, ADD_BOOK }
    public static ReadResult reading(Skill skill, LearnedSkill learned, int level, LifeRank rank, boolean gm) {
        if (skill == null || !defined(skill.getStringId())) return ReadResult.UNKNOWN;
        if (!gm && !eligible(skill.getStringId(), level, rank)) return ReadResult.REQUIREMENTS;
        if (learned == null) return ReadResult.LEARN;
        if (learned.level() >= skill.getMaxLevel()) return ReadResult.FINAL_MAX;
        if (learned.booksUsed() >= bookLimit(skill)) return ReadResult.BOOKS_STORED;
        return ReadResult.ADD_BOOK;
    }
    /** Four catalog ranges, not four advancement requirements. */
    public static int catalogGroup(int level) { return level < 50 ? 1 : level < 200 ? 2 : level < 400 ? 3 : 4; }
}
