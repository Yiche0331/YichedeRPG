package com.yichede.yichederrpg.fivedomain;

import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.rune.SkillRuneManager;
import com.yichede.yichederrpg.skill.rune.SkillRuneRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class FiveDomainRuneRewardService {
    private FiveDomainRuneRewardService() {
    }

    public static ItemStack createUnidentifiedRuneStack(int bossLevel) {
        ItemStack stack = new ItemStack(ModItems.UNIDENTIFIED_FIVE_DOMAIN_RUNE.get());
        RpgItemDataBridge.set(stack, ModDataComponents.FIVE_DOMAIN_RUNE_REWARD_LEVEL, Math.max(1, bossLevel));
        return stack;
    }

    public static void grant(ServerPlayer player, int bossLevel) {
        selectRune(player, bossLevel).ifPresent(rune -> applyRune(player, rune));
    }

    public static Optional<SkillRuneDefinition> selectRune(ServerPlayer player, int bossLevel) {
        SkillContainer skills = RpgPlayerBridge.skills(player);
        List<SkillRuneDefinition> candidates = eligibleRunes(skills, true);
        if (candidates.isEmpty()) {
            candidates = eligibleRunes(skills, false);
        }
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(pickRune(player, candidates, rewardLevel(player, bossLevel)));
    }

    public static boolean applyRune(ServerPlayer player, SkillRuneDefinition rune) {
        if (player == null || rune == null) {
            return false;
        }
        SkillContainer skills = RpgPlayerBridge.skills(player);
        int currentLevel = skills.getRuneLevel(rune.stringId());
        if (currentLevel >= rune.maxLevel()) {
            return false;
        }
        int nextLevel = currentLevel <= 0 ? 1 : Math.min(rune.maxLevel(), currentLevel + 1);
        if (!SkillRuneManager.unlockRune(player, rune.stringId(), nextLevel)) {
            return false;
        }

        MutableComponent message = currentLevel <= 0
                ? Component.translatable("message.yichederrpg.skill_rune.unlocked", rune.displayName(), nextLevel)
                : Component.translatable("message.yichederrpg.skill_rune.upgraded", rune.displayName(), nextLevel);
        RpgPlayerBridge.sendClientMessage(player, message.withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return true;
    }

    private static List<SkillRuneDefinition> eligibleRunes(SkillContainer skills, boolean learnedOnly) {
        List<SkillRuneDefinition> result = new ArrayList<>();
        for (SkillRuneDefinition rune : SkillRuneRegistry.fiveDomainPool()) {
            if (learnedOnly && !skills.hasLearned(rune.skillId())) {
                continue;
            }
            if (skills.getRuneLevel(rune.stringId()) >= rune.maxLevel()) {
                continue;
            }
            result.add(rune);
        }
        result.sort(Comparator
                .comparing((SkillRuneDefinition rune) -> skills.hasLearned(rune.skillId()), Comparator.reverseOrder())
                .thenComparingInt(rune -> skills.getRuneLevel(rune.stringId()))
                .thenComparing((SkillRuneDefinition rune) -> rune.rarity().ordinal(), Comparator.reverseOrder())
                .thenComparing(SkillRuneDefinition::stringId));
        return result;
    }

    private static int rewardLevel(ServerPlayer player, int bossLevel) {
        if (bossLevel > 0) {
            return bossLevel;
        }
        return Math.max(90, PlayerEffectiveLevel.totalGrowthLevel(player) + 15);
    }

    private static SkillRuneDefinition pickRune(ServerPlayer player, List<SkillRuneDefinition> candidates, int bossLevel) {
        int topWindow = Math.min(candidates.size(), Math.max(1, 2 + bossLevel / 80));
        return candidates.get(player.getRandom().nextInt(topWindow));
    }
}
