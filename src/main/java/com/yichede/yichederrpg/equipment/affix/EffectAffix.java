package com.yichede.yichederrpg.equipment.affix;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.Affix;
import com.yichede.yichederrpg.api.equipment.AffixType;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.function.DoubleUnaryOperator;

public class EffectAffix extends Affix {

    private final double minValue;
    private final double maxValue;
    private final String tooltipFormat;
    private final DoubleUnaryOperator displayTransform;

    public EffectAffix(Identifier id, Component displayName, AffixType type,
                       Rarity minimumRarity, Set<EquipmentType> applicableTypes, int weight,
                       int minimumEquipLevel, int tier, double extraPercentPerLevel,
                       double minValue, double maxValue, String tooltipFormat,
                       DoubleUnaryOperator displayTransform) {
        super(id, displayName, type, minimumRarity, applicableTypes, weight,
              minimumEquipLevel, tier, extraPercentPerLevel);
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.tooltipFormat = tooltipFormat;
        this.displayTransform = displayTransform;
    }

    @Override
    public double getMinValue() {
        return minValue;
    }

    @Override
    public double getMaxValue() {
        return maxValue;
    }

    @Override
    public void applyTooltip(ItemStack stack, double value, List<Component> tooltip) {
        double displayValue = displayTransform.applyAsDouble(value);
        tooltip.add(Component.translatable("tooltip.yichederrpg.affix.effect",
                getDisplayName(),
                Component.translatable(tooltipFormat, String.format("%.1f", displayValue))));
    }
}
