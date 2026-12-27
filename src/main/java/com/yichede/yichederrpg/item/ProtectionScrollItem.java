package com.yichede.yichederrpg.item;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;


public class ProtectionScrollItem extends Item {
    
    public ProtectionScrollItem(Properties properties) {
        super(properties);
    }
    
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.protection_scroll.protect").withStyle(style -> style.withColor(0x00FFFF)));
        tooltip.add(Component.translatable("tooltip.yichederrpg.consumed_on_use").withStyle(style -> style.withColor(0xAAAAAA)));
    }
}
