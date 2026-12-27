package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.dungeon.DragonBattle;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragon.class)
abstract class DungeonDragonMixin {
    @Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$pauseEmptyNest(CallbackInfo ci) {
        if (DragonBattle.pause((EnderDragon)(Object)this)) ci.cancel();
    }
    @Inject(method = "checkCrystals", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$localCrystals(CallbackInfo ci) {
        if (DragonBattle.handleCrystals((EnderDragon)(Object)this)) ci.cancel();
    }
    @Redirect(method = "tickDeath", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;globalLevelEvent(ILnet/minecraft/core/BlockPos;I)V"))
    private void yichederrpg$privateSound(ServerLevel level, int type, BlockPos pos, int data) {
        DragonBattle.deathEvent((EnderDragon)(Object)this, level, type, pos, data);
    }
    @Inject(method = "tickDeath", at = @At("TAIL"))
    private void yichederrpg$endFlight(CallbackInfo ci) {
        DragonBattle.animationEnded((EnderDragon)(Object)this);
    }
}
