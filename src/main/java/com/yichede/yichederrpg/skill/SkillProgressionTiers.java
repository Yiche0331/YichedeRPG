package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.job.PlayerClass;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class SkillProgressionTiers {
    public static final int STAGE_NONE = 0;
    public static final int STAGE_APPRENTICE = 1;
    public static final int STAGE_FIRST_ADVANCEMENT = 2;
    public static final int STAGE_SECOND_ADVANCEMENT = 3;
    public static final int STAGE_THIRD_ADVANCEMENT = 4;
    @Deprecated(forRemoval = false)
    public static final int STAGE_FIRST_JOB = STAGE_FIRST_ADVANCEMENT;
    @Deprecated(forRemoval = false)
    public static final int STAGE_SECOND_JOB = STAGE_SECOND_ADVANCEMENT;
    @Deprecated(forRemoval = false)
    public static final int STAGE_THIRD_JOB = STAGE_THIRD_ADVANCEMENT;

    private static final Set<String> APPRENTICE_STAGE_SKILLS = Set.of(
            id("mighty_strike"),
            id("jump_slash"),
            id("sunder_slash"),
            id("armor_break"),
            id("iron_will"),
            id("poison_touch"),
            id("arrow_rain"),
            id("piercing_shot"),
            id("charged_shot"),
            id("tracking_shot"),
            id("retreat_roll"),
            id("mana_bolt"),
            id("steady_grip"),
            id("overcharged_shot"),
            id("spirit_bullet_sweep"),
            id("point_blank_blast")
    );

    private static final Set<String> FIRST_STAGE_SKILLS = Set.of(
            id("charge_slash"),
            id("ground_cleave"),
            id("whirlwind_slash"),
            id("battle_cry"),
            id("ironwall_stance"),
            id("execute_slash"),
            id("backstab_mastery"),
            id("bleeding_cut"),
            id("critical_strike"),
            id("evasion"),
            id("shadow_step"),
            id("smoke_bomb"),
            id("sonic_throw"),
            id("precision_shot"),
            id("steady_aim"),
            id("binding_trap"),
            id("spirit_round"),
            id("startrail_bullet_rain"),
            id("heartpiercer_snipe"),
            id("formation_breaker_grenade"),
            id("mana_shield"),
            id("mana_drain"),
            id("frost_aura"),
            id("fireball_spell"),
            id("lightning_spell"),
            id("freeze_spell"),
            id("earth_spike")
    );

    private static final Set<String> SECOND_STAGE_SKILLS = Set.of(
            id("starburst_stream"),
            id("thorns"),
            id("berserk"),
            id("indomitable_will"),
            id("battle_focus"),
            id("flame_enchant"),
            id("combo_master"),
            id("dual_wield_combo"),
            id("execution"),
            id("assassins_mark"),
            id("explosive_impact"),
            id("echo_ricochet"),
            id("thunder_strike"),
            id("tornado_spell"),
            id("furious_thunder"),
            id("blizzard_spell"),
            id("sword_flight"),
            id("shadow_wings"),
            id("wind_wings"),
            id("spirit_aura_wings"),
            id("thunder_wings")
    );

    private static final Set<String> THIRD_STAGE_SKILLS = Set.of(
            id("holy_counter"),
            id("blade_storm"),
            id("berserker_soul"),
            id("meteor_spell"),
            id("marksman"),
            id("bullet_storm"),
            id("judgment_gun_array"),
            id("heaven_splitter"),
            id("guardian_oath"),
            id("radiant_sword_domain"),
            id("titan_breaker"),
            id("void_chain_slash"),
            id("shadow_lotus"),
            id("nightfall_execution"),
            id("gale_piercer"),
            id("storm_arrow_volley"),
            id("falcon_focus"),
            id("arcane_lance"),
            id("gravity_well"),
            id("mana_barrier")
    );

    private static final Set<String> SKILL_TREE_ENDPOINT_RESERVED_SKILLS = Set.of(
            id("blade_storm"),
            id("berserker_soul")
    );

    private SkillProgressionTiers() {
    }

    public static List<String> firstJobCoreSkills(PlayerClass playerClass) {
        return firstAdvancementCoreSkills(playerClass);
    }

    public static List<String> firstAdvancementCoreSkills(PlayerClass playerClass) {
        List<String> skills = new ArrayList<>(APPRENTICE_STAGE_SKILLS);
        skills.addAll(FIRST_STAGE_SKILLS);
        return skills;
    }

    public static boolean isFirstJobCoreSkill(PlayerClass playerClass, String skillId) {
        return isFirstAdvancementCoreSkill(skillId);
    }

    public static boolean isFirstJobCoreSkill(String skillId) {
        return isFirstAdvancementCoreSkill(skillId);
    }

    public static boolean isFirstAdvancementCoreSkill(PlayerClass playerClass, String skillId) {
        return isFirstAdvancementCoreSkill(skillId);
    }

    public static boolean isFirstAdvancementCoreSkill(String skillId) {
        return isApprenticeStageSkill(skillId) || isFirstStageSkill(skillId);
    }

    public static boolean isApprenticeStageSkill(String skillId) {
        return APPRENTICE_STAGE_SKILLS.contains(skillId);
    }

    public static boolean isFirstStageSkill(String skillId) {
        return FIRST_STAGE_SKILLS.contains(skillId);
    }

    public static boolean isSecondJobTreeCandidate(PlayerClass playerClass, String skillId) {
        return isSecondAdvancementTreeCandidate(skillId);
    }

    public static boolean isSecondJobTreeCandidate(String skillId) {
        return isSecondAdvancementTreeCandidate(skillId);
    }

    public static boolean isSecondAdvancementTreeCandidate(PlayerClass playerClass, String skillId) {
        return isSecondAdvancementTreeCandidate(skillId);
    }

    public static boolean isSecondAdvancementTreeCandidate(String skillId) {
        return SECOND_STAGE_SKILLS.contains(skillId);
    }

    public static boolean isThirdJobReserved(String skillId) {
        return THIRD_STAGE_SKILLS.contains(skillId);
    }

    public static boolean isThirdJobSkill(PlayerClass playerClass, String skillId) {
        return isThirdAdvancementSkill(skillId);
    }

    public static boolean isThirdJobSkill(String skillId) {
        return isThirdAdvancementSkill(skillId);
    }

    public static boolean isThirdAdvancementSkill(PlayerClass playerClass, String skillId) {
        return isThirdAdvancementSkill(skillId);
    }

    public static boolean isThirdAdvancementSkill(String skillId) {
        return THIRD_STAGE_SKILLS.contains(skillId);
    }

    public static boolean hasExplicitStageRule(String skillId) {
        return isApprenticeStageSkill(skillId)
                || isFirstStageSkill(skillId)
                || isSecondAdvancementTreeCandidate(skillId)
                || isThirdAdvancementSkill(skillId);
    }

    public static boolean isSkillTreeEndpointReserved(String skillId) {
        return SKILL_TREE_ENDPOINT_RESERVED_SKILLS.contains(skillId);
    }

    public static boolean isClassExchangeAvailable(PlayerClass playerClass, Skill skill) {
        return SkillClassRequirementHelper.canUse(playerClass, skill);
    }

    public static int playerStage(PlayerClass playerClass) {
        if (playerClass == null || playerClass == PlayerClass.NONE) {
            return STAGE_NONE;
        }
        if (playerClass.isThirdJob()) {
            return STAGE_THIRD_ADVANCEMENT;
        }
        if (playerClass.isSecondJob()) {
            return STAGE_SECOND_ADVANCEMENT;
        }
        if (playerClass.isFirstJob()) {
            return STAGE_FIRST_ADVANCEMENT;
        }
        return playerClass.isApprentice() ? STAGE_APPRENTICE : STAGE_NONE;
    }

    private static String id(String skillPath) {
        return "yichederrpg:" + skillPath;
    }
}
