package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class SpiritFluidPipeItem extends BlockItem {
    public SpiritFluidPipeItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_pipe.transfer")
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_pipe.mode")
                .withStyle(ChatFormatting.GRAY));
    }
}
