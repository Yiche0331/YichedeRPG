package com.yichede.yichederrpg.api.skill;

import net.minecraft.network.chat.Component;

public record SkillCastResult(
    boolean isSuccess,
    FailReason failReason,
    Component message
) {

    public static SkillCastResult success() {
        return new SkillCastResult(true, null, null);
    }

    public static SkillCastResult success(Component message) {
        return new SkillCastResult(true, null, message);
    }

    public static SkillCastResult fail(FailReason reason) {
        return new SkillCastResult(false, reason, reason.getDefaultMessage());
    }

    public static SkillCastResult fail(FailReason reason, Component message) {
        return new SkillCastResult(false, reason, message);
    }

    public enum FailReason {
        NOT_LEARNED("skill_fail.yichederrpg.not_learned"),
        ON_COOLDOWN("skill_fail.yichederrpg.on_cooldown"),
        ON_GCD("skill_fail.yichederrpg.on_gcd"),
        NOT_ENOUGH_MANA("skill_fail.yichederrpg.not_enough_mana"),
        NOT_ENOUGH_STAMINA("skill_fail.yichederrpg.not_enough_stamina"),
        CANNOT_CAST("skill_fail.yichederrpg.cannot_cast"),
        NO_TARGET("skill_fail.yichederrpg.no_target"),
        OUT_OF_RANGE("skill_fail.yichederrpg.out_of_range"),
        CANCELLED("skill_fail.yichederrpg.cancelled");

        private final String translationKey;

        FailReason(String translationKey) {
            this.translationKey = translationKey;
        }

        public Component getDefaultMessage() {
            return Component.translatable(translationKey);
        }
    }
}
