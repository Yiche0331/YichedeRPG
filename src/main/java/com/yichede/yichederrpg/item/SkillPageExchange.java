package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillLearningRules;
import com.yichede.yichederrpg.skill.SkillProgressionTiers;
import com.yichede.yichederrpg.skill.SkillEssenceRules;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class SkillPageExchange {
    private static final List<ExchangeCost> COSTS_ASCENDING = List.of(
            new ExchangeCost(Rarity.COMMON, 16, 0),
            new ExchangeCost(Rarity.UNCOMMON, 24, 0),
            new ExchangeCost(Rarity.RARE, 40, 0),
            new ExchangeCost(Rarity.EPIC, 72, 16),
            new ExchangeCost(Rarity.LEGENDARY, 120, 48)
    );

    private SkillPageExchange() {
    }

    public static List<ExchangeCost> costsAscending() {
        return COSTS_ASCENDING;
    }

    public static ExchangeCost costFor(Rarity rarity) {
        Rarity safeRarity = rarity == null ? Rarity.COMMON : rarity;
        for (ExchangeCost cost : COSTS_ASCENDING) {
            if (cost.rarity() == safeRarity) {
                return cost;
            }
        }
        return COSTS_ASCENDING.getFirst();
    }

    public static List<Offer> offersFor(PlayerClass instructorClass) {
        return offersFor(instructorClass, instructorClass);
    }

    public static List<Offer> offersFor(PlayerClass instructorClass, PlayerClass playerClass) {
        return SkillBookVariants.all().stream()
                .map(SkillPageExchange::createOffer)
                .flatMap(Optional::stream)
                .filter(offer -> isVisibleForCurrentRank(playerClass, offer))
                .sorted(Comparator
                        .comparingInt((Offer offer) -> offer.entry().rarity().ordinal())
                        .thenComparingInt(offer -> offer.pageType() == SkillPageType.COMMON ? 1 : 0)
                        .thenComparing(offer -> offer.entry().skillId()))
                .toList();
    }

    public static List<Offer> offersForStage(PlayerClass instructorClass, PlayerClass playerClass, int stage) {
        int safeStage = Math.max(SkillProgressionTiers.STAGE_APPRENTICE,
                Math.min(SkillProgressionTiers.STAGE_THIRD_ADVANCEMENT, stage));
        return offersFor(instructorClass, playerClass).stream()
                .filter(offer -> shopStageFor(offer) == safeStage)
                .toList();
    }

    public static Optional<Offer> offerFor(PlayerClass instructorClass, String skillId) {
        return offerFor(instructorClass, instructorClass, skillId);
    }

    public static Optional<Offer> offerFor(PlayerClass instructorClass, PlayerClass playerClass, String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return Optional.empty();
        }
        return offersFor(instructorClass, playerClass).stream()
                .filter(offer -> offer.entry().skillId().equals(skillId))
                .findFirst();
    }

    public static boolean exchange(ServerPlayer player, PlayerClass instructorClass, String skillId) {
        PlayerClass safeClass = instructorClass == null ? PlayerClass.NONE : instructorClass.baseClass();
        if (!ClassQuestManager.isNearSkillInstructor(player)
                && (safeClass == PlayerClass.NONE || !ClassQuestManager.isNearClassInstructor(player, safeClass))) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_shop_too_far"), true);
            return false;
        }

        PlayerClass currentStage = ClassQuestManager.data(player).getAdvancementStage();
        Offer offer = offerFor(safeClass, currentStage, skillId).orElse(null);
        if (offer == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_shop_invalid"), true);
            return false;
        }
        Skill skill = skillForEntry(offer.entry()).orElse(null);
        if (skill == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.skill_stage_required",
                    Component.translatable("skill_stage.yichederrpg.third_advancement")
            ), true);
            return false;
        }
        if (!SkillClassRequirementHelper.canLearn(player, skill)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    SkillClassRequirementHelper.learningFailureMessage(player, skill), false);
            return false;
        }

        if (!hasEnough(player, offer)) {
            displayNotEnoughMessage(player, offer);
            return false;
        }

        if (!consumePages(player, offer.pageType(), offer.cost().pageCost())
                || !SkillEssenceRules.consumeEssence(player, offer.cost().essenceCost())) {
            displayNotEnoughMessage(player, offer);
            return false;
        }

        ItemStack reward = SkillBookVariants.createSkillBook(offer.entry());
        giveOrDrop(player, reward);
        if (offer.cost().essenceCost() > 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_exchanged_with_essence",
                    pageName(offer.pageType()), offer.cost().pageCost(), offer.cost().essenceCost(), reward.getHoverName()), true);
        } else {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_exchanged",
                    pageName(offer.pageType()), offer.cost().pageCost(), reward.getHoverName()), true);
        }
        return true;
    }

    public static boolean hasEnough(Player player, Offer offer) {
        if (player == null || offer == null) {
            return false;
        }
        return player.getAbilities().instabuild
                || (countPages(player, offer.pageType()) >= offer.cost().pageCost()
                && SkillEssenceRules.hasEssence(player, offer.cost().essenceCost()));
    }

    public static boolean canLearn(Player player, Offer offer) {
        return player != null && offer != null && skillForEntry(offer.entry())
                .map(skill -> SkillClassRequirementHelper.canLearn(player, skill)).orElse(false);
    }

    public static boolean isStageUnlocked(PlayerClass playerClass, Offer offer) {
        if (offer == null) {
            return false;
        }
        return skillForEntry(offer.entry())
                .map(skill -> canAcquireAtCurrentRank(playerClass, skill))
                .orElse(false);
    }

    public static boolean isStageUnlocked(com.yichede.yichederrpg.progression.LifeRank rank, Offer offer) {
        return offer != null && skillForEntry(offer.entry())
                .map(skill -> SkillClassRequirementHelper.canUse(rank, skill)).orElse(false);
    }

    private static boolean canAcquireAtCurrentRank(PlayerClass playerClass, Skill skill) {
        return SkillClassRequirementHelper.maxLevelFor(playerClass, skill) > 0;
    }

    private static boolean isVisibleForCurrentRank(PlayerClass playerClass, Offer offer) {
        return SkillLearningRules.defined(offer.entry().skillId());
    }

    public static Component stageLabel(Offer offer) {
        return skillForEntry(offer.entry())
                .map(SkillClassRequirementHelper::requirementLabel)
                .orElseGet(() -> Component.translatable("skill_stage.yichederrpg.third_advancement"));
    }

    public static Component weaponLabel(Offer offer) {
        return skillForEntry(offer.entry())
                .map(SkillClassRequirementHelper::weaponRequirementLabel)
                .orElseGet(() -> Component.translatable("skill_weapon.yichederrpg.none"));
    }

    public static int countPages(Player player, SkillPageType pageType) {
        if (player == null || pageType == null) {
            return 0;
        }
        int total = countIn(player.getInventory().getNonEquipmentItems(), pageType);
        total += countIn(java.util.List.of(player.getOffhandItem()), pageType);
        return total;
    }

    private static Optional<Offer> createOffer(SkillBookVariants.SkillBookEntry entry) {
        return skillForEntry(entry)
                .map(skill -> new Offer(entry, pageTypeFor(skill), costFor(entry.rarity())));
    }

    public static int shopStageFor(Offer offer) {
        return offer == null ? 4 : SkillLearningRules.catalogGroup(SkillLearningRules.level(offer.entry().skillId()));
    }

    private static SkillPageType pageTypeFor(Skill skill) {
        if (SkillClassRequirementHelper.isUniversal(skill)) {
            return SkillPageType.COMMON;
        }
        SkillPageType weaponType = SkillPageType.fromWeaponRequirement(SkillWeaponRequirementHelper.requirementFor(skill));
        return weaponType == SkillPageType.COMMON ? SkillPageType.COMMON : weaponType;
    }

    private static Optional<Skill> skillForEntry(SkillBookVariants.SkillBookEntry entry) {
        return RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(entry.skillId()));
    }

    private static int countIn(List<ItemStack> stacks, SkillPageType pageType) {
        int total = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(pageType.item())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static boolean consumePages(Player player, SkillPageType pageType, int amount) {
        if (amount <= 0 || player.getAbilities().instabuild) {
            return true;
        }
        if (countPages(player, pageType) < amount) {
            return false;
        }
        int remaining = consumeFrom(player.getInventory().getNonEquipmentItems(), pageType, amount);
        remaining = consumeFrom(java.util.List.of(player.getOffhandItem()), pageType, remaining);
        player.getInventory().setChanged();
        return remaining <= 0;
    }

    private static int consumeFrom(List<ItemStack> stacks, SkillPageType pageType, int amount) {
        int remaining = amount;
        for (ItemStack stack : stacks) {
            if (remaining <= 0) {
                break;
            }
            if (!stack.is(pageType.item())) {
                continue;
            }
            int consume = Math.min(remaining, stack.getCount());
            stack.shrink(consume);
            remaining -= consume;
        }
        return remaining;
    }

    private static void displayNotEnoughMessage(ServerPlayer player, Offer offer) {
        ItemStack reward = SkillBookVariants.createSkillBook(offer.entry());
        if (offer.cost().essenceCost() > 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_shop_not_enough_essence",
                    reward.getHoverName(), offer.cost().pageCost(), pageName(offer.pageType()), offer.cost().essenceCost()), true);
        } else {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_shop_not_enough",
                    reward.getHoverName(), offer.cost().pageCost(), pageName(offer.pageType())), true);
        }
    }

    private static Component pageName(SkillPageType pageType) {
        return new ItemStack(pageType.item()).getHoverName();
    }

    private static void giveOrDrop(Player player, ItemStack reward) {
        if (!player.getInventory().add(reward)) {
            player.drop(reward, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        player.getInventory().setChanged();
    }

    public record ExchangeCost(Rarity rarity, int pageCost, int essenceCost) {}

    public record Offer(SkillBookVariants.SkillBookEntry entry, SkillPageType pageType, ExchangeCost cost) {}
}
