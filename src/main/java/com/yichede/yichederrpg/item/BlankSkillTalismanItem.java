package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.Consumer;

public class BlankSkillTalismanItem extends Item {
    private final SkillTalismanTier tier;

    public BlankSkillTalismanItem(SkillTalismanTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public SkillTalismanTier tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.blank_skill_talisman.use")
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.blank_skill_talisman.uses", tier.maxUses())
                .withStyle(ChatFormatting.GRAY));
    }
}
