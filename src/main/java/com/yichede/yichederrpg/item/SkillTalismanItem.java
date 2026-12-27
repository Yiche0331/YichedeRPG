package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.ActiveSkill;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class SkillTalismanItem extends Item {
    private final SkillTalismanTier tier;

    public SkillTalismanItem(SkillTalismanTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public SkillTalismanTier tier() {
        return tier;
    }

    public static ItemStack create(SkillTalismanTier tier, String skillId, int level) {
        ItemStack stack = new ItemStack(itemForTier(tier));
        RpgItemDataBridge.set(stack, ModDataComponents.SKILL_ID, skillId);
        RpgItemDataBridge.set(stack, ModDataComponents.SKILL_TALISMAN_LEVEL, Math.max(1, level));
        RpgItemDataBridge.set(stack, ModDataComponents.SKILL_TALISMAN_USES, tier.maxUses());
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        String skillId = RpgItemDataBridge.get(stack, ModDataComponents.SKILL_ID);
        if (skillId == null || skillId.isBlank()) {
            return super.getName(stack);
        }
        return Component.translatable("item.yichederrpg.skill_talisman.named", tier.displayName(), skillName(skillId));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        String skillId = RpgItemDataBridge.get(stack, ModDataComponents.SKILL_ID);
        int uses = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SKILL_TALISMAN_USES, 0);
        if (skillId == null || skillId.isBlank() || uses <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_talisman.empty"), true);
            return InteractionResult.FAIL;
        }

        var skillApi = RPGSystemAPI.getSkillAPI();
        if (skillApi.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_system_unavailable"), true);
            return InteractionResult.FAIL;
        }

        Skill skill = skillApi.get().getSkill(skillId).orElse(null);
        if (!(skill instanceof ActiveSkill)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_talisman.invalid_skill"), true);
            return InteractionResult.FAIL;
        }

        int skillLevel = Math.clamp(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SKILL_TALISMAN_LEVEL, 1),
                1, Math.max(1, skill.getMaxLevel()));

        SkillCastResult result = skill.cast(player, skillLevel);
        if (!result.isSuccess()) {
            if (result.message() != null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, result.message(), true);
            }
            return InteractionResult.FAIL;
        }

        int remaining = Math.max(0, uses - 1);
        if (!player.getAbilities().instabuild) {
            if (remaining <= 0) {
                stack.shrink(1);
            } else {
                RpgItemDataBridge.set(stack, ModDataComponents.SKILL_TALISMAN_USES, remaining);
            }
        }
        player.getCooldowns().addCooldown(stack, 10);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_talisman.cast",
                skill.getDisplayName(), Math.max(0, remaining)), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        String skillId = RpgItemDataBridge.get(stack, ModDataComponents.SKILL_ID);
        if (skillId == null || skillId.isBlank()) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.skill_talisman.empty").withStyle(ChatFormatting.RED));
            return;
        }

        Component skillName = skillName(skillId);
        int skillLevel = Math.max(1, RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SKILL_TALISMAN_LEVEL, 1));
        int uses = Math.max(0, RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SKILL_TALISMAN_USES, tier.maxUses()));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_talisman.skill", skillName)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_talisman.level", skillLevel)
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_talisman.uses", uses, tier.maxUses())
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_talisman.use")
                .withStyle(ChatFormatting.GRAY));
    }

    private static Item itemForTier(SkillTalismanTier tier) {
        return switch (tier) {
            case LOW -> ModItems.SKILL_TALISMAN_LOW.get();
            case MID -> ModItems.SKILL_TALISMAN_MID.get();
            case HIGH -> ModItems.SKILL_TALISMAN_HIGH.get();
        };
    }

    private static Component skillName(String skillId) {
        return RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .map(Skill::getDisplayName)
                .orElse(Component.translatable("skill.yichederrpg.unknown", skillId));
    }
}
