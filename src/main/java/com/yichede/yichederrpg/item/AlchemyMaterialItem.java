package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class AlchemyMaterialItem extends Item {
    private final String displayName;
    private final String description;

    public AlchemyMaterialItem(String displayName, String description, Properties properties) {
        super(properties);
        this.displayName = displayName;
        this.description = description;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(displayName);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (!description.isBlank()) {
            tooltip.accept(Component.literal(description).withStyle(ChatFormatting.GRAY));
        }
    }
}
