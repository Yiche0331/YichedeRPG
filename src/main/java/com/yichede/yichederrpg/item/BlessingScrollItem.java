package com.yichede.yichederrpg.item;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;


public class BlessingScrollItem extends Item {
    
    public BlessingScrollItem(Properties properties) {
        super(properties);
    }
    
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag tooltipFlag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.blessing_scroll.success").withStyle(style -> style.withColor(0x00FF00)));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.blessing_scroll.protect").withStyle(style -> style.withColor(0xAAAAAA)));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.consumed_on_use").withStyle(style -> style.withColor(0xAAAAAA)));
    }
}
