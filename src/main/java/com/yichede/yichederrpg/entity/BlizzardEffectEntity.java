package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.registry.ModEntities;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class BlizzardEffectEntity extends Entity implements GeoEntity {
    private static final RawAnimation STORM = RawAnimation.begin().thenLoop("animation.yichederrpg.blizzard.storm");
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(BlizzardEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> EFFECT_SCALE =
            SynchedEntityData.defineId(BlizzardEffectEntity.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BlizzardEffectEntity(EntityType<? extends BlizzardEffectEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public BlizzardEffectEntity(Level level, Vec3 center, int lifetimeTicks) {
        this(level, center, lifetimeTicks, 1.0F);
    }

    public BlizzardEffectEntity(Level level, Vec3 center, int lifetimeTicks, float scale) {
        this(ModEntities.BLIZZARD_EFFECT.get(), level);
        setPos(center.x, center.y, center.z);
        setLifetime(lifetimeTicks);
        setEffectScale(scale);
    }

    public static void spawnAt(ServerLevel level, Vec3 center, int lifetimeTicks, float scale) {
        level.addFreshEntity(new BlizzardEffectEntity(level, center, lifetimeTicks, scale));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIFETIME, 110);
        builder.define(EFFECT_SCALE, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide()) {
            renderClientStormParticles();
            return;
        }
        if (tickCount > getLifetime()) {
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0D * 96.0D;
    }

    public float getEffectScale() {
        return entityData.get(EFFECT_SCALE);
    }

    private int getLifetime() {
        return entityData.get(LIFETIME);
    }

    private void setLifetime(int lifetimeTicks) {
        entityData.set(LIFETIME, Math.max(20, lifetimeTicks));
    }

    private void setEffectScale(float scale) {
        entityData.set(EFFECT_SCALE, Math.max(0.45F, scale));
    }

    private void renderClientStormParticles() {
        float scale = getEffectScale();
        double radius = 3.7D * scale;
        double height = 5.9D * scale;
        double spin = tickCount * 0.23D;

        for (int i = 0; i < 20; i++) {
            double progress = random.nextDouble();
            double angle = spin + Math.PI * 2.0D * progress + random.nextGaussian() * 0.18D;
            double ring = radius * (0.20D + random.nextDouble() * 0.82D);
            Vec3 pos = position().add(
                    Math.cos(angle) * ring,
                    0.35D + height * random.nextDouble(),
                    Math.sin(angle) * ring
            );
            level().addAlwaysVisibleParticle(
                    ParticleTypes.SNOWFLAKE,
                    true,
                    pos.x,
                    pos.y,
                    pos.z,
                    centeredRandom(0.045D),
                    -0.025D - random.nextDouble() * 0.035D,
                    centeredRandom(0.045D)
            );
        }

        for (int i = 0; i < 5; i++) {
            Vec3 pos = position().add(centeredRandom(radius), 0.35D + random.nextDouble() * height, centeredRandom(radius));
            level().addAlwaysVisibleParticle(
                    ParticleTypes.CLOUD,
                    true,
                    pos.x,
                    pos.y,
                    pos.z,
                    centeredRandom(0.012D),
                    centeredRandom(0.010D),
                    centeredRandom(0.012D)
            );
        }

        if (tickCount % 3 == 0) {
            BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState());
            for (int i = 0; i < 8; i++) {
                double angle = spin + Math.PI * 2.0D * i / 8.0D;
                Vec3 pos = position().add(Math.cos(angle) * radius * 0.75D, 0.12D, Math.sin(angle) * radius * 0.75D);
                level().addAlwaysVisibleParticle(
                        ice,
                        true,
                        pos.x,
                        pos.y,
                        pos.z,
                        centeredRandom(0.025D),
                        0.015D,
                        centeredRandom(0.025D)
                );
            }
        }
    }

    private double centeredRandom(double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Lifetime", getLifetime());
        output.putFloat("Scale", getEffectScale());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.getInt("Lifetime").ifPresent(this::setLifetime);
        setEffectScale(input.getFloatOr("Scale", getEffectScale()));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(STORM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
