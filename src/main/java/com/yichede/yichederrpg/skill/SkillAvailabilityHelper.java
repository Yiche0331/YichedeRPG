package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class SkillAvailabilityHelper {
    private SkillAvailabilityHelper() {
    }

    public static Result check(Player player, Skill skill, String skillId, int learnedLevel, long cooldownEndTick) {
        return check(player, skill, skillId, learnedLevel, cooldownEndTick, true);
    }

    public static Result check(Player player, Skill skill, String skillId, int learnedLevel, long cooldownEndTick,
                               boolean includeCastCondition) {
        return check(SkillClassRequirementHelper.currentClass(player), player, skill, skillId, learnedLevel,
                cooldownEndTick, includeCastCondition);
    }

    public static Result check(PlayerClass playerClass, Player player, Skill skill, String skillId, int learnedLevel,
                               long cooldownEndTick, boolean includeCastCondition) {
        if (player == null || skill == null || skillId == null || skillId.isBlank()) {
            return new Result(State.UNKNOWN, 0);
        }
        if (learnedLevel <= 0) {
            return new Result(State.NOT_LEARNED, 0);
        }

        if (RpgGmTestMode.isEnabled(player) || SkillClientData.isGmTestMode()) {
            return new Result(State.READY, Math.max(1, Math.min(skill.getMaxLevel(), learnedLevel)));
        }

        int effectiveLevel = SkillClassRequirementHelper.effectiveLevel(player, skill, learnedLevel);
        if (effectiveLevel <= 0) {
            return new Result(State.STAGE_LOCKED, 0);
        }
        if (!SkillWeaponRequirementHelper.canUseCurrentWeapon(player, skill)) {
            return new Result(State.WRONG_WEAPON, effectiveLevel);
        }

        long now = player.level().getGameTime();
        if (skill.getType() == SkillType.ACTIVE && cooldownEndTick > now) {
            return new Result(State.ON_COOLDOWN, effectiveLevel);
        }

        Cost cost = adjustedCost(player, skill, effectiveLevel);
        if ((cost.mana() > 0 || cost.stamina() > 0) && RPGSystemAPI.getResourceAPI().isEmpty()) {
            return new Result(State.CANNOT_CAST, effectiveLevel);
        }
        var resourceAPI = RPGSystemAPI.getResourceAPI();
        if (cost.mana() > 0 && resourceAPI.isPresent() && !resourceAPI.get().hasMana(player, cost.mana())) {
            return new Result(State.NOT_ENOUGH_MANA, effectiveLevel);
        }
        if (cost.stamina() > 0 && resourceAPI.isPresent() && !resourceAPI.get().hasStamina(player, cost.stamina())) {
            return new Result(State.NOT_ENOUGH_STAMINA, effectiveLevel);
        }

        if (includeCastCondition && skill.getType() == SkillType.ACTIVE && !skill.canCast(player, effectiveLevel)) {
            return new Result(State.CANNOT_CAST, effectiveLevel);
        }
        return new Result(State.READY, effectiveLevel);
    }

    public static Component label(Result result, Skill skill) {
        return label(result.state(), skill);
    }

    public static Component label(State state, Skill skill) {
        return switch (state) {
            case READY -> Component.translatable(skill != null && skill.getType() == SkillType.PASSIVE
                    ? "skill_availability.yichederrpg.passive_ready"
                    : "skill_availability.yichederrpg.ready");
            case NOT_LEARNED -> Component.translatable("skill_availability.yichederrpg.not_learned");
            case STAGE_LOCKED -> Component.translatable("skill_availability.yichederrpg.stage_locked",
                    SkillClassRequirementHelper.requirementLabel(skill));
            case WRONG_WEAPON -> Component.translatable("skill_availability.yichederrpg.wrong_weapon",
                    SkillWeaponRequirementHelper.requirementLabel(skill));
            case ON_COOLDOWN -> Component.translatable("skill_availability.yichederrpg.on_cooldown");
            case NOT_ENOUGH_MANA -> Component.translatable("skill_availability.yichederrpg.not_enough_mana");
            case NOT_ENOUGH_STAMINA -> Component.translatable("skill_availability.yichederrpg.not_enough_stamina");
            case CANNOT_CAST -> Component.translatable("skill_availability.yichederrpg.cannot_cast");
            case UNKNOWN -> Component.translatable("skill_availability.yichederrpg.unknown");
        };
    }

    public static Component shortLabel(Result result, Skill skill) {
        return shortLabel(result.state(), skill);
    }

    public static Component shortLabel(State state, Skill skill) {
        return switch (state) {
            case READY -> Component.translatable(skill != null && skill.getType() == SkillType.PASSIVE
                    ? "skill_availability.yichederrpg.short.passive_ready"
                    : "skill_availability.yichederrpg.short.ready");
            case NOT_LEARNED -> Component.translatable("skill_availability.yichederrpg.short.not_learned");
            case STAGE_LOCKED -> Component.translatable("skill_availability.yichederrpg.short.stage_locked");
            case WRONG_WEAPON -> Component.translatable("skill_availability.yichederrpg.short.wrong_weapon");
            case ON_COOLDOWN -> Component.translatable("skill_availability.yichederrpg.short.on_cooldown");
            case NOT_ENOUGH_MANA -> Component.translatable("skill_availability.yichederrpg.short.not_enough_mana");
            case NOT_ENOUGH_STAMINA -> Component.translatable("skill_availability.yichederrpg.short.not_enough_stamina");
            case CANNOT_CAST -> Component.translatable("skill_availability.yichederrpg.short.cannot_cast");
            case UNKNOWN -> Component.translatable("skill_availability.yichederrpg.short.unknown");
        };
    }

    public static int color(Result result) {
        return color(result.state());
    }

    public static int color(State state) {
        return switch (state) {
            case READY -> 0xFF2F8A3A;
            case ON_COOLDOWN -> 0xFF8A6A2F;
            case NOT_ENOUGH_MANA, NOT_ENOUGH_STAMINA -> 0xFF2E6FA8;
            case STAGE_LOCKED, WRONG_WEAPON, CANNOT_CAST, NOT_LEARNED, UNKNOWN -> 0xFF9B2B20;
        };
    }

    private static Cost adjustedCost(Player player, Skill skill, int level) {
        int mana = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getManaCost(level)));
        int stamina = SkillTreeRules.adjustCost(player, skill.getStringId(), Math.max(0, skill.getStaminaCost(level)));
        return new Cost(mana, stamina);
    }

    public enum State {
        READY,
        NOT_LEARNED,
        STAGE_LOCKED,
        WRONG_WEAPON,
        ON_COOLDOWN,
        NOT_ENOUGH_MANA,
        NOT_ENOUGH_STAMINA,
        CANNOT_CAST,
        UNKNOWN
    }

    public record Result(State state, int effectiveLevel) {
        public boolean usable() {
            return state == State.READY;
        }
    }

    private record Cost(int mana, int stamina) {
    }
}
