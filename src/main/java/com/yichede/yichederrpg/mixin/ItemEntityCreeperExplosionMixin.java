package com.yichede.yichederrpg.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class ItemEntityCreeperExplosionMixin {

    @Inject(method = "ignoreExplosion", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$ignoreCreeperExplosion(Explosion explosion, CallbackInfoReturnable<Boolean> cir) {
        if (isCreeper(explosion.getDirectSourceEntity()) || isCreeper(explosion.getIndirectSourceEntity())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$preventCreeperExplosionDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        if (source.is(DamageTypeTags.IS_EXPLOSION) && (isCreeper(source.getDirectEntity()) || isCreeper(source.getEntity()))) {
            cir.setReturnValue(false);
        }
    }

    private static boolean isCreeper(Entity entity) {
        return entity instanceof Creeper;
    }
}
