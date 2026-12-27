package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.registry.SkillBookVariants;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class SkillContentAudit {
    private static final Set<String> WEAPON_OPTIONAL_SKILLS = Set.of(
            id("heal"),
            id("life_steal"),
            id("health_regen"),
            id("experience_master"),
            id("treasure_hunter")
    );

    private static final Set<String> DEDICATED_VISUAL_SKILLS = Set.of(
            id("fireball_spell"),
            id("mana_bolt"),
            id("lightning_spell"),
            id("freeze_spell"),
            id("tornado_spell"),
            id("earth_spike"),
            id("furious_thunder"),
            id("blizzard_spell"),
            id("meteor_spell"),
            id("mana_drain"),
            id("mana_shield"),
            id("frost_aura"),
            id("thunder_strike"),
            id("heal"),
            id("life_steal"),
            id("health_regen"),
            id("poison_touch"),
            id("mighty_strike"),
            id("jump_slash"),
            id("sunder_slash"),
            id("charge_slash"),
            id("ground_cleave"),
            id("battle_cry"),
            id("armor_break"),
            id("blade_storm"),
            id("sword_flight"),
            id("bleeding_cut"),
            id("execution"),
            id("execute_slash"),
            id("whirlwind_slash"),
            id("ironwall_stance"),
            id("berserker_soul"),
            id("heaven_splitter"),
            id("guardian_oath"),
            id("radiant_sword_domain"),
            id("titan_breaker"),
            id("shadow_step"),
            id("smoke_bomb"),
            id("assassins_mark"),
            id("sonic_throw"),
            id("void_chain_slash"),
            id("shadow_lotus"),
            id("nightfall_execution"),
            id("arrow_rain"),
            id("charged_shot"),
            id("tracking_shot"),
            id("binding_trap"),
            id("retreat_roll"),
            id("explosive_impact"),
            id("gale_piercer"),
            id("storm_arrow_volley"),
            id("falcon_focus"),
            id("arcane_lance"),
            id("gravity_well"),
            id("mana_barrier"),
            id("steady_grip"),
            id("spirit_round"),
            id("overcharged_shot"),
            id("spirit_bullet_sweep"),
            id("startrail_bullet_rain"),
            id("heartpiercer_snipe"),
            id("formation_breaker_grenade"),
            id("echo_ricochet"),
            id("bullet_storm"),
            id("judgment_gun_array"),
            id("point_blank_blast"),
            id("wind_wings"),
            id("spirit_aura_wings"),
            id("shadow_wings"),
            id("thunder_wings"),
            id("courage_slash"),
            id("starburst_stream"),
            id("ground_stomp"),
            id("stone_throw"),
            id("thorns"),
            id("berserk"),
            id("battle_focus"),
            id("combo_master"),
            id("precision_shot"),
            id("piercing_shot"),
            id("flame_enchant"),
            id("holy_counter")
    );

    private static final Set<String> VISUAL_OPTIONAL_PASSIVES = Set.of(
            id("experience_master"),
            id("treasure_hunter"),
            id("indomitable_will"),
            id("dual_wield_combo"),
            id("backstab_mastery"),
            id("critical_strike"),
            id("evasion"),
            id("iron_will"),
            id("steady_aim"),
            id("marksman")
    );

    private SkillContentAudit() {
    }

    public static Report audit(Collection<Skill> skills) {
        List<Skill> sorted = new ArrayList<>(skills);
        sorted.sort((a, b) -> a.getStringId().compareTo(b.getStringId()));

        Map<SkillWeaponRequirementHelper.Requirement, Integer> byWeapon =
                new EnumMap<>(SkillWeaponRequirementHelper.Requirement.class);
        Map<Integer, Integer> byStage = new TreeMap<>();
        List<String> missingBookEntries = new ArrayList<>();
        List<String> missingStageRules = new ArrayList<>();
        List<String> missingWeaponRequirements = new ArrayList<>();
        List<String> visualGaps = new ArrayList<>();
        int activeCount = 0;
        int passiveCount = 0;

        for (Skill skill : sorted) {
            String skillId = skill.getStringId();
            if (skill.getType() == SkillType.ACTIVE) {
                activeCount++;
            } else {
                passiveCount++;
            }

            SkillWeaponRequirementHelper.Requirement requirement = SkillWeaponRequirementHelper.requirementFor(skill);
            byWeapon.merge(requirement, 1, Integer::sum);
            byStage.merge(SkillClassRequirementHelper.requiredStage(skill), 1, Integer::sum);

            if (SkillBookVariants.find(skillId) == null) {
                missingBookEntries.add(skillId);
            }
            if (!SkillClassRequirementHelper.hasExplicitStageRule(skill)) {
                missingStageRules.add(skillId);
            }
            if (needsWeaponRequirement(skill, requirement)) {
                missingWeaponRequirements.add(skillId);
            }
            if (needsDedicatedVisual(skill)) {
                visualGaps.add(skillId);
            }
        }

        return new Report(sorted.size(), activeCount, passiveCount, byWeapon, byStage,
                missingBookEntries, missingStageRules, missingWeaponRequirements, visualGaps);
    }

    private static boolean needsWeaponRequirement(Skill skill, SkillWeaponRequirementHelper.Requirement requirement) {
        if (skill == null || requirement != SkillWeaponRequirementHelper.Requirement.NONE) {
            return false;
        }
        return skill.getType() == SkillType.ACTIVE && !WEAPON_OPTIONAL_SKILLS.contains(skill.getStringId());
    }

    private static boolean needsDedicatedVisual(Skill skill) {
        if (skill == null) {
            return false;
        }
        String skillId = skill.getStringId();
        if (DEDICATED_VISUAL_SKILLS.contains(skillId)) {
            return false;
        }
        return skill.getType() == SkillType.ACTIVE || !VISUAL_OPTIONAL_PASSIVES.contains(skillId);
    }

    private static String id(String path) {
        return "yichederrpg:" + path;
    }

    public record Report(int totalSkills, int activeSkills, int passiveSkills,
                         Map<SkillWeaponRequirementHelper.Requirement, Integer> byWeapon,
                         Map<Integer, Integer> byStage,
                         List<String> missingBookEntries,
                         List<String> missingStageRules,
                         List<String> missingWeaponRequirements,
                         List<String> visualGaps) {
        public boolean hasBlockingGaps() {
            return !missingBookEntries.isEmpty() || !missingStageRules.isEmpty() || !missingWeaponRequirements.isEmpty();
        }

        public String shortList(List<String> ids, int max) {
            if (ids.isEmpty()) {
                return "-";
            }
            int safeMax = Math.max(1, max);
            List<String> shown = ids.subList(0, Math.min(ids.size(), safeMax));
            String suffix = ids.size() > safeMax ? " +" + (ids.size() - safeMax) : "";
            return String.join(", ", shown) + suffix;
        }
    }
}
