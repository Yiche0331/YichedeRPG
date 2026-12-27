package com.yichede.yichederrpg.equipment.potential;

import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public record PotentialDefinition(
        String id,
        String attributeId,
        boolean percentModifier,
        boolean displayPercent,
        int minTier,
        double[] minValues,
        double[] maxValues
) {
    public double rollValue(int tier, net.minecraft.util.RandomSource random) {
        int index = Math.max(0, Math.min(tier, minValues.length - 1));
        double min = minValues[index];
        double max = maxValues[index];
        double value = min + random.nextDouble() * (max - min);
        return displayPercent ? round(value, 2) : Math.round(value);
    }

    public void apply(AttributeContainer container, double value, Identifier modifierId) {
        AttributeModifier modifier = percentModifier
                ? AttributeModifier.multiplyBase(modifierId, value / 100.0)
                : AttributeModifier.additive(modifierId, value);
        container.addModifier(attributeId, modifier);
    }

    public Component displayLine(double value) {
        String formatted = displayPercent
                ? "+" + format(value) + "%"
                : "+" + format(value);
        return Component.translatable(
                "tooltip.yichederrpg.potential.line",
                Component.translatable("attribute.yichederrpg." + attributeId),
                formatted
        );
    }

    private static double round(double value, int digits) {
        double factor = Math.pow(10, digits);
        return Math.round(value * factor) / factor;
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.001) {
            return String.valueOf((int) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
