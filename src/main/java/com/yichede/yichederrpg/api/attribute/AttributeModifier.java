package com.yichede.yichederrpg.api.attribute;

import net.minecraft.resources.Identifier;

public record AttributeModifier(
    Identifier id,
    double value,
    Operation operation,
    int priority
) {
    
    public static AttributeModifier additive(Identifier id, double value) {
        return new AttributeModifier(id, value, Operation.ADDITIVE, 0);
    }
    
    public static AttributeModifier multiplyBase(Identifier id, double value) {
        return new AttributeModifier(id, value, Operation.MULTIPLY_BASE, 0);
    }
    
    public static AttributeModifier multiplyTotal(Identifier id, double value) {
        return new AttributeModifier(id, value, Operation.MULTIPLY_TOTAL, 0);
    }
    
    public static AttributeModifier multiplyFinal(Identifier id, double value) {
        return new AttributeModifier(id, value, Operation.MULTIPLY_FINAL, 0);
    }
    
    public enum Operation {
        ADDITIVE,
        
        MULTIPLY_BASE,
        
        MULTIPLY_TOTAL,
        
        MULTIPLY_FINAL
    }
}

