package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.config.RPGConfig;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin {

    @Shadow @Final private double minValue;
    @Shadow @Final private double maxValue;

    @Inject(method = "sanitizeValue", at = @At("HEAD"), cancellable = true)
    private void onSanitizeValue(double value, CallbackInfoReturnable<Double> cir) {
        RangedAttribute instance = (RangedAttribute) (Object) this;
        
        // 檢查是否為最大生命值屬性
        if (instance == Attributes.MAX_HEALTH.value()) {
            double configMax = RPGConfig.INSTANCE.monsterMaxHealthCap.get();
            // 使用配置中的上限而不是原版的 1024
            double clamped = Math.max(this.minValue, Math.min(value, configMax));
            cir.setReturnValue(clamped);
        }
    }
}
