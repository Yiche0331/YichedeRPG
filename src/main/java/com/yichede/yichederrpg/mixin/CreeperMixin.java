package com.yichede.yichederrpg.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public abstract class CreeperMixin extends Monster {

    @Shadow private int swell;
    @Shadow private int explosionRadius;

    @Shadow public abstract boolean isPowered();

    @Shadow public abstract void setSwellDir(int swellDir);

    @Shadow private void spawnLingeringCloud() {
    }

    protected CreeperMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$explodeWithSurvivalChance(CallbackInfo ci) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        float explosionPower = this.isPowered() ? 2.0F : 1.0F;
        this.dead = true;
        serverLevel.explode(
                (Creeper) (Object) this,
                this.getX(),
                this.getY(),
                this.getZ(),
                this.explosionRadius * explosionPower,
                Level.ExplosionInteraction.NONE
        );

        if (serverLevel.getRandom().nextDouble() < 0.45D) {
            float maxHealth = this.getMaxHealth();
            float remainingHealth = Math.max(1.0F, this.getHealth() - maxHealth / 3.0F);
            this.dead = false;
            this.setSwellDir(-1);
            this.swell = 0;
            this.setHealth(remainingHealth);
            ci.cancel();
            return;
        }

        this.spawnLingeringCloud();
        this.triggerOnDeathMobEffects(serverLevel, Entity.RemovalReason.KILLED);
        this.discard();
        ci.cancel();
    }
}
