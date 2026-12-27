package com.yichede.yichederrpg.skilltree;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class SkillTreeRules {
    public static final String NODE_SEPARATOR = "#";
    public static final double POWER_PER_RANK = 0.03D;
    public static final double COOLDOWN_REDUCTION_PER_RANK = 0.04D;
    public static final double COST_REDUCTION_PER_RANK = 0.05D;
    public static final double FALLBACK_EFFECT_PER_RANK = 0.02D;
    public static final int UNLOCK_LEVEL = 200;
    public static final int LEVELS_PER_POINT = 5;

    private SkillTreeRules() {
    }

    public static String nodeId(String skillId, SkillTreeNodeType type) {
        return skillId + NODE_SEPARATOR + type.id();
    }

    public static String skillIdFromNode(String nodeId) {
        int split = nodeId == null ? -1 : nodeId.lastIndexOf(NODE_SEPARATOR);
        return split <= 0 ? "" : nodeId.substring(0, split);
    }

    public static SkillTreeNodeType typeFromNode(String nodeId) {
        int split = nodeId == null ? -1 : nodeId.lastIndexOf(NODE_SEPARATOR);
        return split < 0 || split >= nodeId.length() - 1
                ? SkillTreeNodeType.POWER
                : SkillTreeNodeType.fromId(nodeId.substring(split + 1));
    }

    public static int totalPoints(ServerPlayer player) {
        return totalPoints(com.yichede.yichederrpg.progression.LifeProgression.rank(player), player.experienceLevel);
    }

    public static int totalPoints(com.yichede.yichederrpg.progression.LifeRank rank, int level) {
        if (rank.ordinal() < com.yichede.yichederrpg.progression.LifeRank.EXALTED.ordinal() || level < UNLOCK_LEVEL) return 0;
        return 1 + (Math.min(com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL, level) - UNLOCK_LEVEL) / LEVELS_PER_POINT;
    }

    public static int availablePoints(ServerPlayer player) {
        SkillTreeManager.pruneInvalidNodes(player);
        SkillTreeContainer tree = RpgPlayerBridge.skillTree(player);
        return Math.max(0, totalPoints(player) - tree.spentPoints());
    }

    public static double damageMultiplier(Player player, String skillId) {
        double bonus = getRank(player, skillId, SkillTreeNodeType.POWER) * POWER_PER_RANK;
        Skill skill = resolveSkill(skillId);
        if (skill != null) {
            if (!hasAnyCooldown(skill)) {
                bonus += getRank(player, skillId, SkillTreeNodeType.COOLDOWN) * FALLBACK_EFFECT_PER_RANK;
            }
            if (!hasAnyCost(skill)) {
                bonus += getRank(player, skillId, SkillTreeNodeType.COST) * FALLBACK_EFFECT_PER_RANK;
            }
        }
        return 1.0D + bonus;
    }

    public static float adjustBonusDamage(Player player, String skillId, float originalDamage, float modifiedDamage) {
        if (Float.compare(originalDamage, modifiedDamage) == 0) {
            return modifiedDamage;
        }
        float delta = modifiedDamage - originalDamage;
        if (delta <= 0.0F) {
            return modifiedDamage;
        }
        float treeAdjusted = originalDamage + (float) (delta * damageMultiplier(player, skillId));
        return SkillRuneHooks.adjustDamage(player, skillId, treeAdjusted);
    }

    public static float adjustBonusMultiplier(Player player, String skillId, float bonusMultiplier) {
        if (bonusMultiplier <= 0.0F) {
            return bonusMultiplier;
        }
        float treeAdjusted = (float) (bonusMultiplier * damageMultiplier(player, skillId));
        return SkillRuneHooks.adjustDamage(player, skillId, treeAdjusted);
    }

    public static int adjustCooldown(Player player, String skillId, int cooldown) {
        if (cooldown <= 0) {
            return 0;
        }
        double reduction = getRank(player, skillId, SkillTreeNodeType.COOLDOWN) * COOLDOWN_REDUCTION_PER_RANK;
        return Math.max(1, (int) Math.round(cooldown * Math.max(0.0D, 1.0D - reduction)));
    }

    public static int adjustCost(Player player, String skillId, int cost) {
        if (cost <= 0) {
            return 0;
        }
        double reduction = getRank(player, skillId, SkillTreeNodeType.COST) * COST_REDUCTION_PER_RANK;
        return Math.max(1, (int) Math.round(cost * Math.max(0.0D, 1.0D - reduction)));
    }

    public static int getRank(Player player, String skillId, SkillTreeNodeType type) {
        if (player == null || skillId == null || skillId.isBlank()) {
            return 0;
        }
        SkillTreeContainer tree = RpgPlayerBridge.skillTree(player);
        return tree.getRank(nodeId(skillId, type));
    }

    public static boolean isNodeAvailable(Skill skill, SkillTreeNodeType type) {
        if (skill == null || type == null) {
            return false;
        }
        return true;
    }

    public static boolean usesFallbackEffect(Skill skill, SkillTreeNodeType type) {
        if (skill == null || type == null) {
            return false;
        }
        return switch (type) {
            case POWER -> false;
            case COOLDOWN -> !hasAnyCooldown(skill);
            case COST -> !hasAnyCost(skill);
        };
    }

    private static Skill resolveSkill(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return null;
        }
        return RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .orElse(null);
    }

    public static boolean hasAnyCooldown(Skill skill) {
        if (skill == null) {
            return false;
        }
        for (int level = 1; level <= Math.max(1, skill.getMaxLevel()); level++) {
            if (skill.getCooldown(level) > 0) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasAnyCost(Skill skill) {
        if (skill == null) {
            return false;
        }
        for (int level = 1; level <= Math.max(1, skill.getMaxLevel()); level++) {
            if (skill.getManaCost(level) > 0 || skill.getStaminaCost(level) > 0) {
                return true;
            }
        }
        return false;
    }
}
