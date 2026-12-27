package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class PillAshItem extends BoneMealItem {
    public PillAshItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("丹灰");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.literal("可像骨粉一樣使用。").withStyle(ChatFormatting.GRAY));
    }
}
