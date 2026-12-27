package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.monster.MobRpgEligibility;
import com.yichede.yichederrpg.monster.PesticideFrenzyHandler;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.util.List;

public class PesticideArrowEntity extends AbstractArrow implements ItemSupplier {
    private static final double SPLASH_RADIUS = 4.0;

    public PesticideArrowEntity(EntityType<? extends PesticideArrowEntity> type, Level level) {
        super(type, level);
        this.pickup = Pickup.DISALLOWED;
    }

    public PesticideArrowEntity(Level level, LivingEntity shooter, ItemStack pickupItem, ItemStack weapon) {
        super(ModEntities.PESTICIDE_PROJECTILE.get(), shooter, level, pickupItem.copyWithCount(1), weapon.copy());
        this.pickup = Pickup.DISALLOWED;
    }

    public PesticideArrowEntity(Level level, double x, double y, double z, ItemStack pickupItem, ItemStack weapon) {
        super(ModEntities.PESTICIDE_PROJECTILE.get(), x, y, z, level, pickupItem.copyWithCount(1), weapon.copy());
        this.pickup = Pickup.DISALLOWED;
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(ModItems.PESTICIDE.get());
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.PESTICIDE.get());
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!this.level().isClientSide()) {
            splash();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (!this.level().isClientSide()) {
            splash();
        }
    }

    private void splash() {
        if (!(this.level() instanceof ServerLevel serverLevel) || this.isRemoved()) {
            return;
        }

        Entity owner = this.getOwner();
        AABB area = this.getBoundingBox().inflate(SPLASH_RADIUS);
        List<Mob> mobs = serverLevel.getEntitiesOfClass(Mob.class, area, mob ->
                mob.isAlive() && mob != owner && isValidMonsterTarget(mob));

        for (Mob mob : mobs) {
            double distance = Math.sqrt(mob.distanceToSqr(this));
            if (distance > SPLASH_RADIUS) {
                continue;
            }
            applyCurrentHealthDamage(mob, owner);
            PesticideFrenzyHandler.apply(mob);
        }

        serverLevel.sendParticles(
                new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(getItem())),
                this.getX(),
                this.getY(),
                this.getZ(),
                40,
                1.2,
                0.6,
                1.2,
                0.12
        );
        serverLevel.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY(), this.getZ(), 18, 1.0, 0.45, 1.0, 0.08);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.0F, 0.9F);
        this.discard();
    }

    private void applyCurrentHealthDamage(Mob mob, Entity owner) {
        float currentHealth = mob.getHealth();
        if (currentHealth <= 0.5F) {
            return;
        }
        float damage = (float) Math.max(0.5, currentHealth * PesticideFrenzyHandler.currentHealthDamageRatio(mob));
        mob.setHealth(Math.max(0.5F, currentHealth - damage));
        mob.hurtTime = Math.max(mob.hurtTime, 10);
        if (this.level() instanceof ServerLevel serverLevel) {
            DamageSource source = owner instanceof LivingEntity livingOwner
                    ? RpgDamageBridge.mobProjectile(this, livingOwner)
                    : RpgDamageBridge.thrown(this, owner);
            RpgDamageBridge.broadcastDamageEvent(serverLevel, mob, source);
        }
    }

    private static boolean isValidMonsterTarget(Mob mob) {
        return MobRpgEligibility.shouldUseRpgTemplate(mob);
    }
}
