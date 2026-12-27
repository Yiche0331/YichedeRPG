package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class MagicFireballEntity extends ThrowableItemProjectile {

    private float damage = 8.0F;
    private float radius = 2.5F;
    private int burnTicks = 60;

    public MagicFireballEntity(EntityType<? extends MagicFireballEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public MagicFireballEntity(Level level, LivingEntity shooter, float damage, float radius, int burnTicks) {
        super(ModEntities.MAGIC_FIREBALL.get(), shooter, level, new ItemStack(Items.FIRE_CHARGE));
        this.damage = damage;
        this.radius = radius;
        this.burnTicks = burnTicks;
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.FIRE_CHARGE;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        if (this.level().isClientSide()) {
            Vec3 motion = this.getDeltaMovement();
            this.level().addParticle(ModParticles.RPG_EMBER.get(), getX(), getY(), getZ(),
                    -motion.x * 0.04D + centeredRandom(0.018D),
                    -motion.y * 0.04D + centeredRandom(0.018D),
                    -motion.z * 0.04D + centeredRandom(0.018D));
            if (this.random.nextInt(2) == 0) {
                this.level().addParticle(ModParticles.RPG_SMOKE_WISP.get(), getX(), getY(), getZ(),
                        -motion.x * 0.025D,
                        0.012D - motion.y * 0.012D,
                        -motion.z * 0.025D);
            }
            return;
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            if (this.isInWater()) {
                fizzleInWater(serverLevel);
                this.discard();
                return;
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide()) {
            explode(result.getLocation());
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Damage", damage);
        output.putFloat("Radius", radius);
        output.putInt("BurnTicks", burnTicks);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        damage = input.getFloatOr("Damage", damage);
        radius = input.getFloatOr("Radius", radius);
        burnTicks = input.getIntOr("BurnTicks", burnTicks);
    }

    private void fizzleInWater(ServerLevel level) {
        SkillVisualEffects.play(level, SkillVisualEffects.FIREBALL_FIZZLE, position(), 1.0D);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.65F, 1.25F);
    }

    private void explode(Vec3 center) {
        if (!(this.level() instanceof ServerLevel serverLevel) || !(getOwner() instanceof Player caster)) {
            return;
        }

        SpellEntityHelper.hurtEndCrystals(serverLevel, caster, center, radius, damage);

        for (LivingEntity target : SpellArea.livingTargets(serverLevel, caster, center, radius, radius)) {
            double distance = Math.sqrt(target.distanceToSqr(center));
            if (distance > radius) {
                continue;
            }
            float falloff = (float) Math.max(0.45D, 1.0D - distance / radius * 0.45D);
            boolean hurt = SpellDamage.magic(serverLevel, caster, target, damage * falloff);
            if (hurt && burnTicks > 0) {
                RpgDamageBridge.extendFireTicks(target, burnTicks);
            }
        }

        Vec3 lineStart = center;
        Entity owner = getOwner();
        if (owner != null) {
            lineStart = owner.getEyePosition();
        }
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.FIREBALL_EXPLODE, center, lineStart, radius, 1.0F, 0);
        serverLevel.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 1.25F);
    }

    private double centeredRandom(double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }
}
