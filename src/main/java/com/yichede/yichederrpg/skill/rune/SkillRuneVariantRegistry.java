package com.yichede.yichederrpg.skill.rune;

import com.yichede.yichederrpg.api.skill.Skill;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SkillRuneVariantRegistry {
    private static final Set<String> DEDICATED_VARIANTS = Set.of(
            "yichederrpg:life_steal",
            "yichederrpg:health_regen",
            "yichederrpg:thorns",
            "yichederrpg:holy_counter",
            "yichederrpg:heal",
            "yichederrpg:arrow_rain",
            "yichederrpg:berserk",
            "yichederrpg:mana_shield",
            "yichederrpg:poison_touch",
            "yichederrpg:combo_master",
            "yichederrpg:frost_aura",
            "yichederrpg:indomitable_will",
            "yichederrpg:blade_storm",
            "yichederrpg:dual_wield_combo",
            "yichederrpg:backstab_mastery",
            "yichederrpg:bleeding_cut",
            "yichederrpg:execution",
            "yichederrpg:critical_strike",
            "yichederrpg:treasure_hunter",
            "yichederrpg:mana_drain",
            "yichederrpg:experience_master",
            "yichederrpg:thunder_strike",
            "yichederrpg:armor_break",
            "yichederrpg:evasion",
            "yichederrpg:iron_will",
            "yichederrpg:flame_enchant",
            "yichederrpg:battle_focus",
            "yichederrpg:berserker_soul",
            "yichederrpg:shadow_step",
            "yichederrpg:smoke_bomb",
            "yichederrpg:assassins_mark",
            "yichederrpg:sonic_throw",
            "yichederrpg:courage_slash",
            "yichederrpg:starburst_stream",
            "yichederrpg:ground_stomp",
            "yichederrpg:stone_throw",
            "yichederrpg:mighty_strike",
            "yichederrpg:jump_slash",
            "yichederrpg:sunder_slash",
            "yichederrpg:charge_slash",
            "yichederrpg:ground_cleave",
            "yichederrpg:whirlwind_slash",
            "yichederrpg:battle_cry",
            "yichederrpg:ironwall_stance",
            "yichederrpg:execute_slash",
            "yichederrpg:sword_flight",
            "yichederrpg:heaven_splitter",
            "yichederrpg:guardian_oath",
            "yichederrpg:radiant_sword_domain",
            "yichederrpg:titan_breaker",
            "yichederrpg:void_chain_slash",
            "yichederrpg:shadow_lotus",
            "yichederrpg:nightfall_execution",
            "yichederrpg:gale_piercer",
            "yichederrpg:storm_arrow_volley",
            "yichederrpg:falcon_focus",
            "yichederrpg:arcane_lance",
            "yichederrpg:gravity_well",
            "yichederrpg:mana_barrier",
            "yichederrpg:fireball_spell",
            "yichederrpg:mana_bolt",
            "yichederrpg:lightning_spell",
            "yichederrpg:freeze_spell",
            "yichederrpg:tornado_spell",
            "yichederrpg:earth_spike",
            "yichederrpg:furious_thunder",
            "yichederrpg:blizzard_spell",
            "yichederrpg:meteor_spell",
            "yichederrpg:precision_shot",
            "yichederrpg:steady_aim",
            "yichederrpg:piercing_shot",
            "yichederrpg:charged_shot",
            "yichederrpg:tracking_shot",
            "yichederrpg:binding_trap",
            "yichederrpg:retreat_roll",
            "yichederrpg:explosive_impact",
            "yichederrpg:marksman",
            "yichederrpg:wind_wings",
            "yichederrpg:spirit_aura_wings",
            "yichederrpg:shadow_wings",
            "yichederrpg:thunder_wings",
            "yichederrpg:steady_grip",
            "yichederrpg:spirit_round",
            "yichederrpg:overcharged_shot",
            "yichederrpg:spirit_bullet_sweep",
            "yichederrpg:startrail_bullet_rain",
            "yichederrpg:heartpiercer_snipe",
            "yichederrpg:formation_breaker_grenade",
            "yichederrpg:echo_ricochet",
            "yichederrpg:bullet_storm",
            "yichederrpg:judgment_gun_array",
            "yichederrpg:point_blank_blast"
    );

    private SkillRuneVariantRegistry() {
    }

    public static boolean hasDedicatedVariant(String skillId) {
        return skillId != null && DEDICATED_VARIANTS.contains(skillId);
    }

    public static int dedicatedVariantCount() {
        return DEDICATED_VARIANTS.size();
    }

    public static List<String> missingDedicatedVariants(Collection<Skill> skills) {
        if (skills == null || skills.isEmpty()) {
            return List.of();
        }
        Set<String> missing = new LinkedHashSet<>();
        for (Skill skill : skills) {
            if (skill == null) {
                continue;
            }
            String skillId = skill.getStringId();
            if (!hasDedicatedVariant(skillId)) {
                missing.add(skillId);
            }
        }
        return missing.stream().sorted().toList();
    }
}
