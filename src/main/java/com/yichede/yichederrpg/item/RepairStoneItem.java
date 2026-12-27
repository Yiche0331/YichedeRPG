package com.yichede.yichederrpg.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class RepairStoneItem extends Item {

    public RepairStoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.repair_stone.use").withStyle(style -> style.withColor(0x55FF55)));
        tooltip.add(Component.translatable("tooltip.yichederrpg.repair_stone.cost").withStyle(style -> style.withColor(0xAAAAAA)));
    }
}
