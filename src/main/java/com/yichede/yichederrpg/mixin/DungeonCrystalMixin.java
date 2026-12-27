package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.dungeon.DragonBattle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndCrystal.class)
abstract class DungeonCrystalMixin {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$isolateCrystal(ServerLevel level, DamageSource source, float amount,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (DragonBattle.rejectHit((EndCrystal)(Object)this, level, source)) cir.setReturnValue(false);
    }
    @Inject(method = "onDestroyedBy", at = @At("HEAD"))
    private void yichederrpg$notifyNest(ServerLevel level, DamageSource source, CallbackInfo ci) {
        DragonBattle.destroyed((EndCrystal)(Object)this, level, source);
    }
}
