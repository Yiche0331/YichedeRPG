package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class MeteorEntity extends ThrowableItemProjectile implements GeoEntity {
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.yichederrpg.meteor.fly");

    private float damage = 40.0F;
    private float radius = 3.5F;
    private int burnTicks = 80;
    private boolean exploded = false;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public MeteorEntity(Level level, LivingEntity shooter, float damage, float radius, int burnTicks) {
        super(ModEntities.METEOR.get(), shooter, level, new ItemStack(Items.MAGMA_BLOCK));
        this.damage = damage;
        this.radius = radius;
        this.burnTicks = burnTicks;
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.MAGMA_BLOCK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(FLY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved() || exploded) {
            return;
        }

        if (this.level().isClientSide()) {
            renderClientTrail();
            return;
        }

        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }

        if (this.isInWater()) {
            renderSteam(level);
            explode(this.position(), 0.55F, false);
            this.discard();
            return;
        }

        if (this.tickCount > 90 || this.getY() < level.getMinY() - 4) {
            explode(this.position(), 1.0F, true);
            this.discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide() && !exploded) {
            explode(result.getLocation(), 1.0F, true);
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

    private void renderClientTrail() {
        Vec3 motion = getDeltaMovement();
        Vec3 backward = motion.lengthSqr() > 0.001D ? motion.normalize().scale(-0.055D) : Vec3.ZERO;
        Vec3 tail = motion.lengthSqr() > 0.001D ? position().subtract(motion.normalize().scale(0.75D)) : position();

        for (int i = 0; i < 8; i++) {
            double spread = 0.34D;
            level().addAlwaysVisibleParticle(ParticleTypes.FLAME, true,
                    getX() + centeredRandom(spread),
                    getY() + centeredRandom(spread),
                    getZ() + centeredRandom(spread),
                    backward.x + centeredRandom(0.035D),
                    backward.y + 0.018D + random.nextDouble() * 0.025D,
                    backward.z + centeredRandom(0.035D));
        }
        for (int i = 0; i < 6; i++) {
            level().addAlwaysVisibleParticle(ParticleTypes.SMALL_FLAME, true,
                    tail.x + centeredRandom(0.48D),
                    tail.y + centeredRandom(0.48D),
                    tail.z + centeredRandom(0.48D),
                    backward.x + centeredRandom(0.045D),
                    backward.y + centeredRandom(0.035D),
                    backward.z + centeredRandom(0.045D));
        }
        for (int i = 0; i < 3; i++) {
            level().addAlwaysVisibleParticle(ParticleTypes.SMOKE, true,
                    tail.x + centeredRandom(0.52D),
                    tail.y + centeredRandom(0.52D),
                    tail.z + centeredRandom(0.52D),
                    backward.x * 0.55D + centeredRandom(0.025D),
                    0.012D + random.nextDouble() * 0.025D,
                    backward.z * 0.55D + centeredRandom(0.025D));
        }
        if (random.nextFloat() < 0.38F) {
            level().addAlwaysVisibleParticle(ParticleTypes.LAVA, true,
                    getX() + centeredRandom(0.20D),
                    getY() + centeredRandom(0.20D),
                    getZ() + centeredRandom(0.20D),
                    centeredRandom(0.02D),
                    0.02D + random.nextDouble() * 0.03D,
                    centeredRandom(0.02D));
        }
    }

    private void renderSteam(ServerLevel level) {
        SkillVisualEffects.play(level, SkillVisualEffects.METEOR_STEAM, position(), radius);
        level.playSound(null, getX(), getY(), getZ(),
                SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 0.65F);
    }

    private void explode(Vec3 center, float damageScale, boolean ignite) {
        if (!(this.level() instanceof ServerLevel level) || !(getOwner() instanceof Player caster)) {
            return;
        }
        exploded = true;

        float finalDamage = Math.max(1.0F, damage * damageScale);
        SpellEntityHelper.hurtEndCrystals(level, caster, center.add(0.0D, 0.8D, 0.0D), radius + 1.2D, finalDamage);
        for (LivingEntity target : SpellArea.livingTargets(level, caster, center, radius + 1.0D, radius + 2.0D)) {
            double horizontal = SpellArea.horizontalDistance(target.position(), center);
            if (horizontal > radius + target.getBbWidth()) {
                continue;
            }

            float falloff = (float) Math.max(0.58D, 1.0D - horizontal / Math.max(0.1D, radius) * 0.42D);
            boolean hurt = SpellDamage.magic(level, caster, target, Math.max(1.0F, finalDamage * falloff));
            if (hurt && ignite && burnTicks > 0) {
                RpgDamageBridge.extendFireTicks(target, burnTicks);
            }
            if (!SpellControlHelper.isControlImmune(target)) {
                Vec3 push = target.position().subtract(center);
                if (push.lengthSqr() > 0.001D) {
                    push = push.normalize().scale(0.45D);
                    target.setDeltaMovement(target.getDeltaMovement().add(push.x, 0.35D, push.z));
                    target.syncVelocity = true;
                }
            }
        }

        renderImpact(level, center, ignite);
    }

    private void renderImpact(ServerLevel level, Vec3 center, boolean fiery) {
        SkillVisualEffects.play(level, fiery ? SkillVisualEffects.METEOR_IMPACT : SkillVisualEffects.METEOR_IMPACT_DAMPENED,
                center, radius);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.25F, 0.68F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.PLAYERS, 0.72F, 0.82F);
    }

    private double centeredRandom(double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }
}
