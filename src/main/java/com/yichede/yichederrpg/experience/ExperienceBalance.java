package com.yichede.yichederrpg.experience;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.quest.QuestDifficulty;
import net.minecraft.world.entity.player.Player;

public final class ExperienceBalance {
    private static final double VANILLA_ORB_MULTIPLIER = 0.20;

    private ExperienceBalance() {}

    public static int applyPlayerProgression(int amount, int playerLevel) {
        return scale(amount, getPlayerProgressionMultiplier(playerLevel));
    }

    public static int applyQuestRewardBalance(int amount, QuestDifficulty difficulty, QuestRewardKind kind, int playerLevel) {
        double multiplier = getPlayerProgressionMultiplier(playerLevel);
        multiplier *= switch (kind) {
            case TUTORIAL -> 0.70;
            case STANDARD -> switch (difficulty) {
                case EASY -> 0.75;
                case NORMAL -> 0.85;
                case HARD -> 0.95;
            };
            case LONG_COMMISSION -> switch (difficulty) {
                case EASY -> 0.95;
                case NORMAL -> 1.05;
                case HARD -> 1.15;
            };
            case BOSS -> 1.20;
            case MAIN_STORY -> 1.35;
            case DUNGEON_EVENT -> 1.05;
        };
        return scale(amount, multiplier);
    }

    public static int applyDynamicQuestReward(int amount, QuestDifficulty difficulty, QuestRewardKind kind, Player player) {
        if (amount <= 0) {
            return 0;
        }
        int playerLevel = player != null ? player.experienceLevel : 0;
        int needed = getXpNeededForRewardBalance(player, playerLevel);
        int levelBased = scale(needed, getQuestLevelPercent(difficulty, kind));
        int balancedConfigured = applyQuestRewardBalance(amount, difficulty, kind, playerLevel);
        int cap = scale(needed, getQuestLevelCap(kind));
        int result = Math.max(amount, Math.max(levelBased, balancedConfigured));
        return Math.max(1, Math.min(result, Math.max(amount, cap)));
    }

    public static int applyDynamicQuestReward(int amount, QuestDifficulty difficulty, QuestRewardKind kind, int playerLevel) {
        if (amount <= 0) {
            return 0;
        }
        int needed = getBaseXpNeededForLevel(playerLevel);
        int levelBased = scale(needed, getQuestLevelPercent(difficulty, kind));
        int balancedConfigured = applyQuestRewardBalance(amount, difficulty, kind, playerLevel);
        int cap = scale(needed, getQuestLevelCap(kind));
        int result = Math.max(amount, Math.max(levelBased, balancedConfigured));
        return Math.max(1, Math.min(result, Math.max(amount, cap)));
    }

    public static double getPlayerProgressionMultiplier(int playerLevel) {
        // Character level already determines level-up cost. Do not penalize it a second time.
        return 1.0;
    }

    public static int getXpNeededForLevel(int level) {
        return com.yichede.yichederrpg.progression.LifeGrowthRules.xpNeeded(level);
    }

    private static int getBaseXpNeededForLevel(int level) {
        return getXpNeededForLevel(level);
    }

    public static int getXpNeededForLevel(Player player, int level) {
        return getXpNeededForLevel(level);
    }

    private static int getXpNeededForRewardBalance(Player player, int level) {
        int baseRequirement = getBaseXpNeededForLevel(level);
        return baseRequirement;
    }

    public static int getTotalExperienceForLevel(int level) {
        return (int) com.yichede.yichederrpg.progression.LifeGrowthRules.totalXp(level);
    }

    public static int getTotalExperienceForLevel(Player player, int level) {
        return getTotalExperienceForLevel(level);
    }

    public static int getExperienceNeededToReachLevel(Player player, int targetLevel) {
        return com.yichede.yichederrpg.progression.LifeGrowthRules.xpToLevel(
                player.experienceLevel, player.experienceProgress, targetLevel);
    }

    public static int grantExperienceAndGetActual(Player player, int amount) {
        if (player == null || amount <= 0) {
            return 0;
        }
        int before = getCurrentTotalExperience(player);
        amount = previewReward(player, amount);
        if (amount <= 0) return 0;
        player.giveExperiencePoints(amount);
        int after = getCurrentTotalExperience(player);
        return Math.max(0, after - before);
    }

    /** All mod reward sources share this one multiplier. Not used for already-earned breakthrough carry. */
    public static int previewReward(Player player, int amount) {
        if (player == null || amount <= 0) return 0;
        var rank = com.yichede.yichederrpg.progression.LifeProgression.rank(player);
        long room = (long) getExperienceNeededToReachLevel(player, rank.lastLevel())
                + Math.max(0L, com.yichede.yichederrpg.progression.LifeGrowthRules.reserveLimit(rank)
                - com.yichede.yichederrpg.progression.LifeProgression.reserve(player));
        int scaled = com.yichede.yichederrpg.progression.CombatBalance.reward((double) amount
                * com.yichede.yichederrpg.config.RPGConfig.INSTANCE.globalExpPenalty.get());
        return (int) Math.min(room, scaled);
    }

    public static int capToPlayerLevelLimit(int amount, Player player) {
        if (amount <= 0) {
            return 0;
        }
        if (player == null) {
            return amount;
        }

        int maxLevel = getEffectiveExperienceLevelCap();
        if (player.experienceLevel >= maxLevel) {
            return 0;
        }

        int allowed = getExperienceNeededToReachLevel(player, maxLevel);
        if (allowed <= 0) {
            return 0;
        }
        return Math.min(amount, allowed);
    }

    public static int calculateMonsterBaseExperience(int mobLevel, Rarity rarity, boolean dungeon) {
        return com.yichede.yichederrpg.progression.CombatBalance.monsterExperience(mobLevel, rarity.getExpMultiplier(),
                com.yichede.yichederrpg.config.RPGConfig.INSTANCE.xpBaseExponent.get(),
                dungeon ? com.yichede.yichederrpg.config.RPGConfig.INSTANCE.dungeonExpMultiplier.get() : 1.0);
    }

    public static int scaleVanillaExperienceOrb(int amount) {
        return scale(amount, VANILLA_ORB_MULTIPLIER);
    }

    public static int scale(int amount, double multiplier) {
        if (amount <= 0 || multiplier <= 0) {
            return 0;
        }
        return Math.max(1, com.yichede.yichederrpg.progression.CombatBalance.reward(amount * multiplier));
    }

    private static double lerp(double from, double to, double t) {
        double clamped = Math.max(0.0, Math.min(1.0, t));
        return from + (to - from) * clamped;
    }

    private static int getEffectiveExperienceLevelCap() {
        return com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL;
    }




    private static int getCurrentTotalExperience(Player player) {
        int level = Math.max(0, player.experienceLevel);
        int currentLevelExperience = (int) Math.floor(
                Math.max(0.0F, Math.min(player.experienceProgress, 0.999999F))
                        * getXpNeededForLevel(player, level)
        );
        long total = (long) getTotalExperienceForLevel(player, level) + currentLevelExperience
                + com.yichede.yichederrpg.progression.LifeProgression.reserve(player);
        return total > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0L, total);
    }

    private static double getQuestLevelPercent(QuestDifficulty difficulty, QuestRewardKind kind) {
        double base = switch (kind) {
            case TUTORIAL -> 0.035;
            case STANDARD -> 0.055;
            case LONG_COMMISSION -> 0.080;
            case BOSS -> 0.120;
            case MAIN_STORY -> 0.130;
            case DUNGEON_EVENT -> 0.070;
        };
        double difficultyMultiplier = switch (difficulty) {
            case EASY -> 0.85;
            case NORMAL -> 1.00;
            case HARD -> 1.25;
        };
        return base * difficultyMultiplier;
    }

    private static double getQuestLevelCap(QuestRewardKind kind) {
        return switch (kind) {
            case TUTORIAL -> 0.16;
            case STANDARD -> 0.22;
            case LONG_COMMISSION -> 0.30;
            case BOSS -> 0.45;
            case MAIN_STORY -> 0.50;
            case DUNGEON_EVENT -> 0.28;
        };
    }

    public enum QuestRewardKind {
        TUTORIAL,
        STANDARD,
        LONG_COMMISSION,
        BOSS,
        MAIN_STORY,
        DUNGEON_EVENT
    }
}
