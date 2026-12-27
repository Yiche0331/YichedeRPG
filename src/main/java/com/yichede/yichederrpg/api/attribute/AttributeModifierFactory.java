package com.yichede.yichederrpg.api.attribute;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public class AttributeModifierFactory {
    
    public static net.minecraft.world.entity.ai.attributes.AttributeModifier create(
            net.minecraft.resources.Identifier id, double value, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation operation) {
        // 1.21.10 需要 priority 參數，預設為 0 (Normal)
        // 注意：這裡假設 1.21.10 的構造函數是 (id, value, operation, priority)
        // 如果是 record，則直接調用構造函數
        return new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, value, operation);
    }
}

