package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import com.yichede.yichederrpg.fivedomain.FiveDomainRuneRewardService;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.rune.SkillRuneEffectText;
import com.yichede.yichederrpg.skill.rune.SkillRuneRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class SkillRuneItem extends Item {
    public SkillRuneItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(SkillRuneDefinition rune) {
        if (rune == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(ModItems.SKILL_RUNE.get());
        RpgItemDataBridge.set(stack, ModDataComponents.SKILL_RUNE_ID, rune.stringId());
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Optional<SkillRuneDefinition> rune = rune(stack);
        if (rune.isEmpty()) {
            return super.getName(stack);
        }
        return Component.translatable("item.yichederrpg.skill_rune.named", rune.get().displayName());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.FAIL;
        }

        Optional<SkillRuneDefinition> rune = rune(stack);
        if (rune.isEmpty()) {
            RpgPlayerBridge.sendClientMessage(serverPlayer,
                    Component.translatable("message.yichederrpg.skill_rune.invalid").withStyle(ChatFormatting.RED),
                    true);
            return InteractionResult.FAIL;
        }

        SkillContainer skills = RpgPlayerBridge.skills(serverPlayer);
        int currentLevel = skills.getRuneLevel(rune.get().stringId());
        if (currentLevel >= rune.get().maxLevel()) {
            RpgPlayerBridge.sendClientMessage(serverPlayer,
                    Component.translatable("message.yichederrpg.skill_rune.maxed", rune.get().displayName()).withStyle(ChatFormatting.RED),
                    true);
            return InteractionResult.FAIL;
        }

        if (!FiveDomainRuneRewardService.applyRune(serverPlayer, rune.get())) {
            RpgPlayerBridge.sendClientMessage(serverPlayer,
                    Component.translatable("message.yichederrpg.skill_rune.invalid").withStyle(ChatFormatting.RED),
                    true);
            return InteractionResult.FAIL;
        }

        if (!serverPlayer.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        Optional<SkillRuneDefinition> rune = rune(stack);
        if (rune.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.skill_rune.invalid").withStyle(ChatFormatting.RED));
            return;
        }

        SkillRuneDefinition definition = rune.get();
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_rune.skill", skillName(definition.skillId()))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.rarity", definition.rarity().getDisplayComponent()));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_rune.domain", domainName(definition.domain()))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_rune.max_level", definition.maxLevel())
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(SkillRuneEffectText.variantLine(definition).withStyle(ChatFormatting.AQUA));
        tooltip.add(SkillRuneEffectText.levelLine(definition).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_rune.use")
                .withStyle(ChatFormatting.GREEN));
    }

    private static Optional<SkillRuneDefinition> rune(ItemStack stack) {
        return SkillRuneRegistry.get(RpgItemDataBridge.get(stack, ModDataComponents.SKILL_RUNE_ID));
    }

    private static Component skillName(String skillId) {
        return RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .map(Skill::getDisplayName)
                .orElse(Component.translatable("skill.yichederrpg.unknown", skillId));
    }

    private static Component domainName(String domain) {
        if (domain == null || domain.isBlank()) {
            return Component.translatable("rune_domain.yichederrpg.unknown");
        }
        return Component.translatable("rune_domain.yichederrpg." + domain, domain);
    }
}
