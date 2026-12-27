package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.slf4j.Logger;

import java.lang.reflect.Field;

public final class AttributeRangePatcher {

    private AttributeRangePatcher() {}

    public static void expandMaxHealth(double newMax) {
        patchMaxValue(Attributes.MAX_HEALTH, newMax, YiCheDeRPG.LOGGER);
    }

    private static void patchMaxValue(Holder<Attribute> attributeHolder, double newMax, Logger logger) {
        try {
            Attribute attribute = attributeHolder.value();
            
            // 在 1.21.10 中，MAX_HEALTH 是 RangedAttribute，maxValue 是 final 欄位
            if (attribute instanceof RangedAttribute ranged) {
                double currentMax = ranged.getMaxValue();
                if (currentMax < newMax) {
                    logger.warn("MAX_HEALTH 當前上限為 {}，配置要求 {}，但無法修改（RangedAttribute.maxValue 是 final）。" +
                            "請使用自定義屬性系統來處理更高的生命值上限。", currentMax, newMax);
                } else {
                    logger.debug("MAX_HEALTH 當前上限為 {}，配置要求 {}，無需修改。", currentMax, newMax);
                }
                return;
            }
            
            // 嘗試通過反射修改（舊版本兼容，但可能不會成功）
            Field maxField = Attribute.class.getDeclaredField("maxValue");
            maxField.setAccessible(true);
            double oldMax = maxField.getDouble(attribute);
            maxField.setDouble(attribute, newMax);
            logger.info("Expanded max value for attribute {}: {} -> {}", attribute.getDescriptionId(), oldMax, newMax);
        } catch (NoSuchFieldException e) {
            // 在 1.21.10 中，Attribute 類沒有 maxValue 欄位，這是正常的
            logger.debug("Max value field not found on Attribute; attribute {} uses RangedAttribute with final maxValue", 
                    attributeHolder.unwrapKey().map(Object::toString).orElse("unknown"));
        } catch (IllegalAccessException e) {
            logger.warn("Failed to access maxValue; cannot patch {}", attributeHolder.unwrapKey().map(Object::toString).orElse("unknown"), e);
        } catch (Exception e) {
            logger.warn("Unexpected error patching maxValue for {}", attributeHolder.unwrapKey().map(Object::toString).orElse("unknown"), e);
        }
    }
}

