package com.yichede.yichederrpg.skilltree;

import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;
import java.util.function.Supplier;

public final class SkillTreeRuntimeContext {
    private static final ThreadLocal<CastContext> CURRENT = new ThreadLocal<>();

    private SkillTreeRuntimeContext() {
    }

    public static <T> T withSkill(Player player, String skillId, Supplier<T> action) {
        CastContext previous = CURRENT.get();
        CURRENT.set(new CastContext(player.getUUID(), skillId));
        try {
            return action.get();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    public static float adjustDamage(Player caster, float damage) {
        CastContext context = CURRENT.get();
        if (caster == null || context == null || !context.playerId.equals(caster.getUUID())) {
            return damage;
        }
        float treeAdjusted = (float) Math.max(1.0D, damage * SkillTreeRules.damageMultiplier(caster, context.skillId));
        return SkillRuneHooks.adjustDamage(caster, context.skillId, treeAdjusted);
    }

    private record CastContext(UUID playerId, String skillId) {
    }
}
