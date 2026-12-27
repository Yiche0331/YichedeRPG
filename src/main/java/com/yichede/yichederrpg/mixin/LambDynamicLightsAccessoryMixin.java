package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.client.AccessoryLightClientData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.lambdaurora.lambdynlights.LambDynLights", remap = false)
public abstract class LambDynamicLightsAccessoryMixin {

    @Inject(method = "getLivingEntityLuminanceFromItems", at = @At("RETURN"), cancellable = true)
    private static void yichederrpg$includeLanternAccessory(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        if (entity instanceof Player player) {
            int lanternLuminance = AccessoryLightClientData.getForPlayer(player);
            if (lanternLuminance > cir.getReturnValueI()) {
                cir.setReturnValue(lanternLuminance);
            }
        }
    }
}
