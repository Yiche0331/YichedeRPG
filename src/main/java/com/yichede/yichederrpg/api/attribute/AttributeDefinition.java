package com.yichede.yichederrpg.api.attribute;

import net.minecraft.network.chat.Component;

public record AttributeDefinition(
    String id,
    Component displayName,
    double defaultValue,
    double minValue,
    double maxValue,
    boolean isPrimary,
    String formula
) {
    
    public static AttributeDefinition primary(String id, Component displayName, double defaultValue) {
        return new AttributeDefinition(id, displayName, defaultValue, 0, Double.MAX_VALUE, true, null);
    }
    
    public static AttributeDefinition derived(String id, Component displayName, double defaultValue, String formula) {
        return new AttributeDefinition(id, displayName, defaultValue, 0, Double.MAX_VALUE, false, formula);
    }
    
    public static AttributeDefinition withRange(String id, Component displayName, double defaultValue, 
                                                 double minValue, double maxValue, boolean isPrimary) {
        return new AttributeDefinition(id, displayName, defaultValue, minValue, maxValue, isPrimary, null);
    }
    
    public boolean isDerived() {
        return !isPrimary && formula != null;
    }
    
    public double clamp(double value) {
        return Math.max(minValue, Math.min(maxValue, value));
    }
}

