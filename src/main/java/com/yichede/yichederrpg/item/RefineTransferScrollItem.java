package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class RefineTransferScrollItem extends Item {
    public RefineTransferScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.refine_transfer_scroll.use").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.refine_transfer_scroll.loss").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.consumed_on_use").withStyle(ChatFormatting.GRAY));
    }
}
