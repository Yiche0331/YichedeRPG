package com.yichede.yichederrpg.skill.rune;

import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

public final class SkillRuneHooks {
    private SkillRuneHooks() {
    }

    public static Optional<SkillRuneDefinition> activeRune(Player player, String skillId) {
        return SkillRuneManager.equippedRune(player, skillId);
    }

    public static boolean isActive(Player player, String skillId, String runeId) {
        return activeRune(player, skillId)
                .map(definition -> definition.stringId().equals(runeId))
                .orElse(false);
    }

    public static boolean hasVariant(Player player, String skillId) {
        return variantLevel(player, skillId) > 0;
    }

    public static int variantLevel(Player player, String skillId) {
        return SkillRuneManager.equippedRuneLevel(player, skillId);
    }

    public static float adjustDamage(Player player, String skillId, float damage) {
        return damage;
    }

    public static int adjustCost(Player player, String skillId, int cost) {
        return cost;
    }

    public static int adjustCooldown(Player player, String skillId, int cooldown) {
        return cooldown;
    }
}
