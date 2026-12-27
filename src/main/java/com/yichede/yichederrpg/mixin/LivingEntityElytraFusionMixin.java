package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.equipment.ElytraFusionHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityElytraFusionMixin {

    @Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$tickFusedArmorFlight(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!ElytraFusionHelper.isFused(chest)) {
            return;
        }

        if (entity.isFallFlying()
                && !entity.onGround()
                && !entity.isPassenger()
                && !entity.hasEffect(MobEffects.LEVITATION)
                && ElytraFusionHelper.flightTick(chest, entity, entity.getFallFlyingTicks())) {
            ci.cancel();
        }
    }
}
