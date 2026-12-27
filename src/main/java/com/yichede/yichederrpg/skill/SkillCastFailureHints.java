package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.skill.Skill;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.Set;

public final class SkillCastFailureHints {
    private static final Set<String> TARGET_REQUIRED_SKILLS = Set.of(
            id("courage_slash"),
            id("stone_throw"),
            id("mighty_strike"),
            id("jump_slash"),
            id("sunder_slash"),
            id("execute_slash"),
            id("bleeding_cut"),
            id("execution"),
            id("shadow_step"),
            id("assassins_mark"),
            id("sonic_throw"),
            id("arrow_rain"),
            id("charged_shot"),
            id("tracking_shot"),
            id("binding_trap"),
            id("mana_bolt"),
            id("mana_drain"),
            id("heartpiercer_snipe"),
            id("echo_ricochet"),
            id("void_chain_slash"),
            id("nightfall_execution"),
            id("gale_piercer"),
            id("arcane_lance")
    );

    private SkillCastFailureHints() {
    }

    public static Component emptySlot(int slot) {
        return Component.translatable("message.yichederrpg.skill_cast.empty_slot", slot + 1);
    }

    public static Component invalidSlot(int slot) {
        return Component.translatable("message.yichederrpg.skill_cast.invalid_slot", slot + 1);
    }

    public static Component unknownSkill(String skillId) {
        return Component.translatable("message.yichederrpg.skill_cast.unknown_skill", skillId);
    }

    public static Component notActiveSkill(Skill skill) {
        return Component.translatable("message.yichederrpg.skill_cast.not_active",
                skill == null ? Component.empty() : skill.getDisplayName());
    }

    public static Component cannotCast(Player player, Skill skill, int level) {
        if (skill == null) {
            return Component.translatable("skill_fail.yichederrpg.cannot_cast");
        }
        if (player != null && player.isPassenger()) {
            return Component.translatable("message.yichederrpg.skill_cast.passenger");
        }
        String skillId = skill.getStringId();
        if (TARGET_REQUIRED_SKILLS.contains(skillId)) {
            return Component.translatable("message.yichederrpg.skill_cast.no_target_or_range", skill.getDisplayName());
        }
        if (id("retreat_roll").equals(skillId)) {
            return Component.translatable("message.yichederrpg.skill_cast.retreat_blocked");
        }
        if (skillId.endsWith("_wings")) {
            return Component.translatable("message.yichederrpg.skill_cast.flight_blocked");
        }
        return Component.translatable("message.yichederrpg.skill_cast.condition_failed", skill.getDisplayName(), level);
    }

    private static String id(String path) {
        return "yichederrpg:" + path;
    }
}
