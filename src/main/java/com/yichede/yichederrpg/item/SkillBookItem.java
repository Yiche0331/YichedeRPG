package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillLearningRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public class SkillBookItem extends Item {

    public SkillBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        SkillBookVariants.applyModelData(stack);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        String skillId = RpgItemDataBridge.get(stack, ModDataComponents.SKILL_ID);
        if (skillId == null || skillId.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_book_no_skill"), true);
            return InteractionResult.FAIL;
        }

        var skillAPI = RPGSystemAPI.getSkillAPI();
        if (skillAPI.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_system_unavailable"), true);
            return InteractionResult.FAIL;
        }

        var skill = skillAPI.get().getSkill(skillId).orElse(null);
        if (skill == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_learn_failed"), true);
            return InteractionResult.FAIL;
        }
        if (stack.isEmpty() || !(player instanceof ServerPlayer)) return InteractionResult.FAIL;
        var existing = RpgPlayerBridge.skills(player).getLearnedSkill(skillId);
        var decision = SkillLearningRules.reading(skill, existing, PlayerEffectiveLevel.totalGrowthLevel(player),
                com.yichede.yichederrpg.progression.LifeProgression.rank(player),
                com.yichede.yichederrpg.gm.RpgGmTestMode.isEnabled(player));
        if (decision != SkillLearningRules.ReadResult.LEARN && decision != SkillLearningRules.ReadResult.ADD_BOOK) {
            Component reason = decision == SkillLearningRules.ReadResult.REQUIREMENTS
                    ? SkillClassRequirementHelper.learningFailureMessage(player, skill)
                    : Component.translatable("skill_learning.yichederrpg." + decision.name().toLowerCase(Locale.ROOT));
            RpgPlayerBridge.sendClientMessage(player, reason, false);
            return InteractionResult.FAIL;
        }

        if (skillAPI.get().hasLearned(player, skillId)) {
            var container = RpgPlayerBridge.skills(player);
            var learned = container.getLearnedSkill(skillId);
            if (learned == null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_data_failed"), true);
                return InteractionResult.FAIL;
            }
            container.updateLearnedSkill(skillId, learned.addBook());
            if (player instanceof ServerPlayer serverPlayer) {
                com.yichede.yichederrpg.network.packet.SyncSkillsPacket.sync(serverPlayer);
                TutorialQuestManager.recordSkillLearned(serverPlayer);
            }
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("skill_learning.yichederrpg.book_added", learned.booksUsed() + 1, SkillLearningRules.bookLimit(skill)), true);
            stack.shrink(1);
            return InteractionResult.CONSUME;
        }

        boolean success = skillAPI.get().learnSkill(player, skillId);
        if (!success) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_learn_failed"), true);
            return InteractionResult.FAIL;
        }

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_learned"), true);
        if (player instanceof ServerPlayer serverPlayer) {
            TutorialQuestManager.recordSkillLearned(serverPlayer);
        }
        stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        String skillId = RpgItemDataBridge.get(stack, ModDataComponents.SKILL_ID);
        if (skillId != null && !skillId.isEmpty()) {
            var skillAPI = RPGSystemAPI.getSkillAPI();
            var skill = skillAPI.flatMap(api -> api.getSkill(skillId));
            Component skillName = skill
                    .map(com.yichede.yichederrpg.api.skill.Skill::getDisplayName)
                    .orElse(Component.translatable("skill.yichederrpg.unknown", skillId));
            tooltip.add(Component.translatable("tooltip.yichederrpg.skill_book.skill", skillName).withStyle(style -> style.withColor(0xFFFF00)));
            skill.ifPresent(def -> {
                tooltip.add(Component.translatable("tooltip.yichederrpg.skill_book.type_simple",
                        skillTypeName(def)).withStyle(style -> style.withColor(0xD0D0D0)));
                tooltip.add(SkillClassRequirementHelper.requirementLabel(def).copy().withColor(0x66CCFF));
                tooltip.add(Component.translatable("skill_learning.yichederrpg.free").withColor(0xAAAAAA));
                if (SkillClassRequirementHelper.hasWeaponRequirement(def)) {
                    tooltip.add(Component.translatable("skill_learning.yichederrpg.casting_weapon",
                            SkillClassRequirementHelper.weaponRequirementLabel(def)).withStyle(style -> style.withColor(0xFFCC66)));
                }
                tooltip.add(Component.translatable("tooltip.yichederrpg.skill_book.effect",
                        skillSummary(def)).withStyle(style -> style.withColor(0x88FF88)));
                appendSkillPreview(tooltip, def, 1, false);
                appendSkillCostPreview(tooltip, def, 1, false);
                tooltip.add(Component.translatable("tooltip.yichederrpg.skill_book.learn_rule")
                        .withStyle(style -> style.withColor(0xAAAAAA)));
            });
        }

        Integer rarityOrdinal = RpgItemDataBridge.get(stack, ModDataComponents.RARITY);
        if (rarityOrdinal != null && rarityOrdinal >= 0 && rarityOrdinal < Rarity.values().length) {
            Rarity rarity = Rarity.values()[rarityOrdinal];
            tooltip.add(Component.translatable("tooltip.yichederrpg.rarity", rarity.getDisplayComponent()));
        }
    }

    private static Component skillTypeName(Skill skill) {
        return Component.translatable(skill.getType() == SkillType.ACTIVE
                ? "tooltip.yichederrpg.skill_book.type.active"
                : "tooltip.yichederrpg.skill_book.type.passive");
    }

    private static Component skillSummary(Skill skill) {
        return Component.translatable("skill_summary.yichederrpg." + skill.getId().getPath());
    }

    private static void appendSkillPreview(List<Component> tooltip, Skill skill, int level, boolean maxLevel) {
        tooltip.add(Component.translatable(maxLevel
                        ? "tooltip.yichederrpg.skill_book.max_effect"
                        : "tooltip.yichederrpg.skill_book.level_effect",
                level,
                skill.getDescription(level)).withStyle(style -> style.withColor(maxLevel ? 0xFFCC66 : 0x88FF88)));
    }

    private static void appendSkillCostPreview(List<Component> tooltip, Skill skill, int level, boolean maxLevel) {
        if (!hasVisibleCostOrCooldown(skill, level)) {
            return;
        }
        tooltip.add(Component.translatable(maxLevel
                        ? "tooltip.yichederrpg.skill_book.max_cost"
                        : "tooltip.yichederrpg.skill_book.level_cost",
                level,
                skillCostLine(skill, level)).withStyle(style -> style.withColor(0x88CCFF)));
    }

    private static boolean hasVisibleCostOrCooldown(Skill skill, int level) {
        return "yichederrpg:mana_shield".equals(skill.getStringId())
                || Math.max(0, skill.getManaCost(level)) > 0
                || Math.max(0, skill.getStaminaCost(level)) > 0
                || Math.max(0, skill.getCooldown(level)) > 0;
    }

    private static Component skillCostLine(Skill skill, int level) {
        int manaCost = Math.max(0, skill.getManaCost(level));
        int staminaCost = Math.max(0, skill.getStaminaCost(level));
        int cooldownTicks = Math.max(0, skill.getCooldown(level));
        Component cost = "yichederrpg:mana_shield".equals(skill.getStringId())
                ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.dynamic_mana_shield")
                : resourceCostLine(skill, manaCost, staminaCost);
        Component cooldown = cooldownTicks <= 0
                ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.none")
                : Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.seconds", formatSeconds(cooldownTicks / 20.0));
        return Component.translatable("screen.yichederrpg.rpg_menu.skill_cost_line", cost, cooldown);
    }

    private static Component resourceCostLine(Skill skill, int manaCost, int staminaCost) {
        if (manaCost <= 0 && staminaCost <= 0) {
            return Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.none");
        }
        boolean perSecond = skill.getPassiveTriggerType() == Skill.PassiveTriggerType.CONTINUOUS;
        Component mana = manaCost <= 0
                ? null
                : perSecond
                        ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.mana_per_second", manaCost)
                        : Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.mana", manaCost);
        Component stamina = staminaCost <= 0
                ? null
                : perSecond
                        ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.stamina_per_second", staminaCost)
                        : Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.stamina", staminaCost);
        if (mana != null && stamina != null) {
            return Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.combined", mana, stamina);
        }
        return mana != null ? mana : stamina;
    }

    private static String formatSeconds(double seconds) {
        if (Math.abs(seconds - Math.rint(seconds)) < 0.001) {
            return Integer.toString((int) Math.rint(seconds));
        }
        return String.format(Locale.ROOT, "%.1f", seconds);
    }
}
