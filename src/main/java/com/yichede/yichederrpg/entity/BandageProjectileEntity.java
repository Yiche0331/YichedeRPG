package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class BandageProjectileEntity extends ThrowableItemProjectile {
    private static final float ATTACK_DAMAGE_SCALE = 0.65F;
    private static final int SLOW_DURATION_TICKS = 60;

    public BandageProjectileEntity(EntityType<? extends BandageProjectileEntity> type, Level level) {
        super(type, level);
    }

    public BandageProjectileEntity(Level level, LivingEntity shooter) {
        super(ModEntities.BANDAGE_PROJECTILE.get(), shooter, level, new ItemStack(Items.STRING));
    }

    @Override
    protected Item getDefaultItem() {
        return Items.STRING;
    }

    private ParticleOptions getParticle() {
        return ParticleTypes.POOF;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            ParticleOptions particle = this.getParticle();
            for (int i = 0; i < 12; i++) {
                this.level().addParticle(
                        particle,
                        this.getX(),
                        this.getY(),
                        this.getZ(),
                        (this.random.nextDouble() - 0.5D) * 0.08D,
                        (this.random.nextDouble() - 0.5D) * 0.08D,
                        (this.random.nextDouble() - 0.5D) * 0.08D
                );
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide()) {
            return;
        }

        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target == owner) {
            return;
        }

        float damage = 4.0F;
        boolean hurt;
        if (owner instanceof LivingEntity livingOwner) {
            damage = Math.max(2.0F, (float) livingOwner.getAttributeValue(Attributes.ATTACK_DAMAGE) * ATTACK_DAMAGE_SCALE);
            hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.mobProjectile(this, livingOwner), damage);
        } else {
            hurt = RpgDamageBridge.hurt(target, RpgDamageBridge.thrown(this, owner), damage);
        }

        if (hurt && target instanceof LivingEntity livingTarget) {
            RpgDamageBridge.addEffect(livingTarget, new MobEffectInstance(MobEffects.SLOWNESS, SLOW_DURATION_TICKS, 0), owner);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide()) {
            if (this.level() instanceof ServerLevel serverLevel) {
                SkillVisualEffects.play(serverLevel, SkillVisualEffects.MUMMY_CAPTAIN_BANDAGE_HIT,
                        position(), 1.0D, 1.0F, 0);
            }
            this.level().broadcastEntityEvent(this, (byte) 3);
            this.level().playSound(null, this.blockPosition(), SoundEvents.WOOL.breakSound().orElseThrow().value(), SoundSource.HOSTILE, 0.8F, 1.35F);
            this.discard();
        }
    }
}
