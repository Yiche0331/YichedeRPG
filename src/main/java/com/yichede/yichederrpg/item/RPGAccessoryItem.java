package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.accessory.AccessoryDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class RPGAccessoryItem extends Item {

    private final AccessoryDefinition definition;

    public RPGAccessoryItem(AccessoryDefinition definition, Properties properties) {
        super(properties);
        this.definition = definition;
    }

    public AccessoryDefinition definition() {
        return definition;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable(definition.slotType().tooltipKey()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.accessory.not_refinable").withStyle(ChatFormatting.DARK_GRAY));

        if (definition.hasSet()) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.accessory.set", Component.translatable(definition.setNameKey()))
                    .withStyle(ChatFormatting.GOLD));
        }

        for (AccessoryDefinition.AttributeBonus bonus : definition.attributeBonuses()) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.accessory.attribute",
                            bonus.nameComponent(), bonus.formattedValue())
                    .withStyle(bonus.value() >= 0 ? ChatFormatting.AQUA : ChatFormatting.RED));
        }

        if (definition.rangedDamagePercent() != 0.0) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.accessory.attribute",
                            Component.translatable("attribute.yichederrpg.ranged_damage"),
                            "+" + String.format(java.util.Locale.ROOT, "%.0f", definition.rangedDamagePercent()) + "%")
                    .withStyle(ChatFormatting.AQUA));
        }
        if (definition.bowDrawSpeedPercent() != 0.0) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.accessory.attribute",
                            Component.translatable("attribute.yichederrpg.bow_draw_speed"),
                            "+" + String.format(java.util.Locale.ROOT, "%.0f", definition.bowDrawSpeedPercent()) + "%")
                    .withStyle(ChatFormatting.AQUA));
        }

        for (String key : definition.specialTooltipKeys()) {
            tooltip.add(Component.translatable(key).withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}
