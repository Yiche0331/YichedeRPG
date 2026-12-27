package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class SpiritFluidPumpItem extends BlockItem {
    public SpiritFluidPumpItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_pump.placement")
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_pump.sources")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_pump.output")
                .withStyle(ChatFormatting.GRAY));
    }
}
