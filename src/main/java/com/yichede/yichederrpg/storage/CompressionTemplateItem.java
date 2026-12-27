package com.yichede.yichederrpg.storage;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class CompressionTemplateItem extends Item {
    public CompressionTemplateItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        int maxUses = Math.max(1, stack.getMaxDamage());
        int remaining = Math.max(0, maxUses - stack.getDamageValue());
        tooltip.accept(Component.translatable("tooltip.yichederrpg.compression_template.line1")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.compression_template.uses", remaining, maxUses)
                .withStyle(ChatFormatting.AQUA));
        PsynergyCompressionRecipes.forTemplate(stack).ifPresent(recipe -> {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.compression_template.recipe")
                    .withStyle(ChatFormatting.GOLD));
            for (ItemStack ingredient : recipe.visibleIngredients()) {
                tooltip.accept(Component.translatable("tooltip.yichederrpg.compression_template.material",
                                ingredient.getHoverName(), ingredient.getCount())
                        .withStyle(ChatFormatting.GRAY));
            }
            tooltip.accept(Component.translatable("tooltip.yichederrpg.compression_template.output",
                            recipe.outputStack().getHoverName())
                    .withStyle(ChatFormatting.GREEN));
        });
    }
}
