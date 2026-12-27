package com.yichede.yichederrpg.api.skill;

import com.yichede.yichederrpg.api.Rarity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Objects;

public record SkillRuneDefinition(
        Identifier id,
        String skillId,
        Component displayName,
        Component description,
        Rarity rarity,
        String domain,
        int maxLevel,
        double damageBonusPerLevel,
        double costReductionPerLevel,
        double cooldownReductionPerLevel
) {
    public SkillRuneDefinition {
        Objects.requireNonNull(id, "id");
        skillId = requireText(skillId, "skillId");
        displayName = Objects.requireNonNull(displayName, "displayName");
        description = Objects.requireNonNull(description, "description");
        rarity = Objects.requireNonNull(rarity, "rarity");
        domain = requireText(domain, "domain");
        if (maxLevel <= 0) {
            throw new IllegalArgumentException("maxLevel must be positive");
        }
        if (damageBonusPerLevel < 0.0D || costReductionPerLevel < 0.0D || cooldownReductionPerLevel < 0.0D) {
            throw new IllegalArgumentException("rune modifiers must not be negative");
        }
    }

    public String stringId() {
        return id.toString();
    }

    public boolean matchesSkill(String candidateSkillId) {
        return skillId.equals(candidateSkillId);
    }

    public int clampLevel(int level) {
        return Math.max(0, Math.min(level, maxLevel));
    }

    public float adjustDamage(float damage, int level) {
        return (float) (damage * damageMultiplier(level));
    }

    public int adjustCost(int cost, int level) {
        if (cost <= 0) {
            return 0;
        }
        return Math.max(0, (int) Math.round(cost * costMultiplier(level)));
    }

    public int adjustCooldown(int cooldown, int level) {
        if (cooldown <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(cooldown * cooldownMultiplier(level)));
    }

    public double damageMultiplier(int level) {
        return 1.0D + damageBonusPerLevel * clampLevel(level);
    }

    public double costMultiplier(int level) {
        return Math.max(0.0D, 1.0D - costReductionPerLevel * clampLevel(level));
    }

    public double cooldownMultiplier(int level) {
        return Math.max(0.0D, 1.0D - cooldownReductionPerLevel * clampLevel(level));
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
