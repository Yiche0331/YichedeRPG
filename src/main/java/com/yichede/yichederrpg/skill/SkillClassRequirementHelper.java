package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.job.ClassQuestContainer;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SkillClassRequirementHelper {
    private static final Rarity APPRENTICE_MAX_RARITY = Rarity.UNCOMMON;

    private static final Set<String> UNIVERSAL_SKILLS = Set.of(
            id("life_steal"),
            id("health_regen"),
            id("heal"),
            id("experience_master"),
            id("treasure_hunter"),
            id("courage_slash"),
            id("ground_stomp"),
            id("stone_throw")
    );
    private static final Set<String> NOVICE_ONLY_SKILLS = Set.of(
            id("ground_stomp"),
            id("stone_throw")
    );

    private SkillClassRequirementHelper() {
    }

    public static boolean isUniversal(Skill skill) {
        return skill != null && UNIVERSAL_SKILLS.contains(skill.getStringId());
    }

    public static boolean isNoviceOnly(Skill skill) {
        return skill != null && NOVICE_ONLY_SKILLS.contains(skill.getStringId());
    }

    public static List<PlayerClass> requiredClasses(Skill skill) {
        return List.of();
    }

    public static List<PlayerClass> themedClasses(Skill skill) {
        if (skill == null || isUniversal(skill)) {
            return List.of();
        }
        return switch (SkillWeaponRequirementHelper.requirementFor(skill)) {
            case MELEE, ANY_WEAPON -> List.of(PlayerClass.WARRIOR);
            case DAGGER -> List.of(PlayerClass.ASSASSIN);
            case RANGED -> List.of(PlayerClass.HUNTER);
            case FIREARM -> List.of(PlayerClass.SPIRIT_GUNNER);
            case STAFF -> List.of(PlayerClass.MAGE);
            case NONE -> List.of();
        };
    }

    public static boolean canUse(Player player, Skill skill) {
        if (skill != null && RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        return maxLevelFor(player, skill) > 0;
    }

    public static boolean canLearn(Player player, Skill skill) {
        if (player == null || skill == null || !SkillLearningRules.defined(skill.getStringId())) return false;
        return learningGm(player) || SkillLearningRules.eligible(skill.getStringId(),
                PlayerEffectiveLevel.totalGrowthLevel(player), com.yichede.yichederrpg.progression.LifeProgression.rank(player));
    }

    public static int requiredTotalGrowthLevel(Skill skill) {
        return skill == null ? Integer.MAX_VALUE : SkillLearningRules.level(skill.getStringId());
    }

    public static boolean meetsLearningLevel(Player player, Skill skill) {
        return player != null && PlayerEffectiveLevel.totalGrowthLevel(player) >= requiredTotalGrowthLevel(skill);
    }

    public static boolean canUse(PlayerClass playerClass, Skill skill) {
        if (skill != null && SkillClientData.isGmTestMode()) {
            return true;
        }
        return maxLevelFor(playerClass, skill) > 0;
    }

    public static int maxLevelFor(Player player, Skill skill) {
        if (skill == null || player == null) return 0;
        if (RpgGmTestMode.isEnabled(player)) return skill.getMaxLevel();
        return maxLevelFor(com.yichede.yichederrpg.progression.LifeProgression.rank(player), skill);
    }

    public static int maxLevelFor(PlayerClass playerClass, Skill skill) {
        int rank = playerClass == null ? 0 : playerClass.isThirdJob() ? 5 : playerClass.isSecondJob() ? 4 : playerClass.isFirstJob() ? 3 : playerClass.isApprentice() ? 1 : 0;
        return maxLevelFor(com.yichede.yichederrpg.progression.LifeRank.byId(rank), skill);
    }

    public static int effectiveLevel(Player player, Skill skill, int learnedLevel) {
        return Math.max(0, Math.min(learnedLevel, maxLevelFor(player, skill)));
    }

    public static int effectiveLevel(PlayerClass playerClass, Skill skill, int learnedLevel) {
        int max = maxLevelFor(playerClass, skill);
        if (max <= 0 || learnedLevel <= 0) {
            return 0;
        }
        return Math.min(learnedLevel, max);
    }

    public static int noviceCap(Skill skill) {
        return skill == null ? 0 : Math.max(1, skill.getMaxLevel() / 4);
    }

    public static com.yichede.yichederrpg.progression.LifeRank requiredLifeRank(Skill skill) {
        return skill == null ? com.yichede.yichederrpg.progression.LifeRank.ORIGIN : SkillLearningRules.rank(skill.getStringId());
    }

    public static int maxLevelFor(com.yichede.yichederrpg.progression.LifeRank rank, Skill skill) {
        if (skill == null || !SkillLearningRules.defined(skill.getStringId()) || rank == null || rank.ordinal() < requiredLifeRank(skill).ordinal()) return 0;
        return Math.max(1, (skill.getMaxLevel() * (rank.ordinal() + 1) + 6) / 7);
    }

    public static boolean canUse(com.yichede.yichederrpg.progression.LifeRank rank, Skill skill) {
        return maxLevelFor(rank, skill) > 0;
    }

    public static int effectiveLevel(com.yichede.yichederrpg.progression.LifeRank rank, Skill skill, int learned) {
        return Math.max(0, Math.min(learned, maxLevelFor(rank, skill)));
    }

    public static boolean isWithinApprenticeRarityLimit(Skill skill) {
        if (skill == null || isUniversal(skill)) {
            return true;
        }
        SkillBookVariants.SkillBookEntry entry = SkillBookVariants.find(skill.getStringId());
        return entry != null && entry.rarity().ordinal() <= APPRENTICE_MAX_RARITY.ordinal();
    }

    public static boolean hasExplicitStageRule(Skill skill) {
        return skill != null && SkillLearningRules.defined(skill.getStringId());
    }

    public static Component requirementLabel(Skill skill) {
        if (skill == null || !SkillLearningRules.defined(skill.getStringId()))
            return Component.translatable("skill_learning.yichederrpg.unknown");
        return Component.translatable("skill_learning.yichederrpg.requirement", requiredTotalGrowthLevel(skill),
                Component.translatable(requiredLifeRank(skill).translationKey()));
    }

    private static boolean learningGm(Player player) {
        return player != null && (player.level().isClientSide() ? SkillClientData.isGmTestMode() : RpgGmTestMode.isEnabled(player));
    }

    public static java.util.List<Component> learningFailures(Player player, Skill skill) {
        java.util.List<Component> failures = new java.util.ArrayList<>();
        if (skill == null || !SkillLearningRules.defined(skill.getStringId())) {
            failures.add(Component.translatable("skill_learning.yichederrpg.unknown")); return failures;
        }
        if (player == null) return failures;
        if (learningGm(player)) return failures;
        int level = PlayerEffectiveLevel.totalGrowthLevel(player);
        var rank = com.yichede.yichederrpg.progression.LifeProgression.rank(player);
        if (level < requiredTotalGrowthLevel(skill)) failures.add(Component.translatable(
                "skill_learning.yichederrpg.need_level", requiredTotalGrowthLevel(skill), level));
        if (rank.ordinal() < requiredLifeRank(skill).ordinal()) failures.add(Component.translatable(
                "skill_learning.yichederrpg.need_rank", Component.translatable(requiredLifeRank(skill).translationKey()),
                Component.translatable(rank.translationKey())));
        return failures;
    }

    public static Component learningFailureMessage(Player player, Skill skill) {
        var result = Component.translatable("skill_learning.yichederrpg.denied");
        for (Component failure : learningFailures(player, skill)) result.append(" ").append(failure);
        return result;
    }

    public static boolean hasWeaponRequirement(Skill skill) {
        return SkillWeaponRequirementHelper.hasWeaponRequirement(skill);
    }

    public static Component weaponRequirementLabel(Skill skill) {
        return SkillWeaponRequirementHelper.requirementLabel(skill);
    }

    public static int requiredStage(Skill skill) {
        return SkillLearningRules.catalogGroup(requiredTotalGrowthLevel(skill));
    }

    public static PlayerClass currentClass(Player player) {
        if (player == null) {
            return PlayerClass.NONE;
        }
        try {
            ClassQuestContainer container = RpgPlayerBridge.classQuests(player);
            return container.getAdvancementStage();
        } catch (Exception ignored) {
            return PlayerClass.NONE;
        }
    }

    private static String id(String skillPath) {
        return "yichederrpg:" + skillPath;
    }

    private static String stageTranslationKey(int stage) {
        return switch (stage) {
            case SkillProgressionTiers.STAGE_APPRENTICE -> "skill_stage.yichederrpg.apprentice";
            case SkillProgressionTiers.STAGE_FIRST_ADVANCEMENT -> "skill_stage.yichederrpg.first_advancement";
            case SkillProgressionTiers.STAGE_SECOND_ADVANCEMENT -> "skill_stage.yichederrpg.second_advancement";
            case SkillProgressionTiers.STAGE_THIRD_ADVANCEMENT -> "skill_stage.yichederrpg.third_advancement";
            default -> "skill_stage.yichederrpg.none";
        };
    }
}
