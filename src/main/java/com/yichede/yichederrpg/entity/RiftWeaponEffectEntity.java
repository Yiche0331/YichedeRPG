package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class RiftWeaponEffectEntity extends Entity implements GeoEntity {
    public static final int RIFT_JUDICATOR = 0;
    public static final int VOID_FAULT = 1;
    public static final int STARFALL = 2;
    public static final int JUDGMENT = 3;
    public static final int ABYSS_ECHO = 4;
    public static final int GATEBREAKER = 5;
    public static final int SHADOWSTEP = 6;
    public static final int VENOMFANG = 7;
    public static final int BLOODTRACE_MARK = 8;
    public static final int BLOODTRACE_BURST = 9;
    public static final int NIGHTCROW_EVADE = 10;
    public static final int NIGHTCROW_COUNTER = 11;
    public static final int SOULBREAKER = 12;
    public static final int PHANTOM_FANG = 13;
    public static final int APPRENTICE = 14;
    public static final int PYROCORE = 15;
    public static final int THUNDERCALL = 16;
    public static final int FROSTSTAR = 17;
    public static final int TEMPEST = 18;
    public static final int ASTRAL = 19;
    public static final int FROSTMOON = 20;
    public static final int THUNDERFEATHER = 21;
    public static final int BLOODTHORN = 22;
    public static final int VOID_DRAW = 23;
    public static final int MIASMA_VINE = 24;
    public static final int DAWNSTAR = 25;

    private static final int MIN_EFFECT = RIFT_JUDICATOR;
    private static final int MAX_EFFECT = DAWNSTAR;

    private static final EntityDataAccessor<Integer> EFFECT_TYPE =
            SynchedEntityData.defineId(RiftWeaponEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> EFFECT_SCALE =
            SynchedEntityData.defineId(RiftWeaponEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(RiftWeaponEffectEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation SLASH =
            RawAnimation.begin().thenPlay("animation.yichederrpg.rift_weapon.slash");
    private static final RawAnimation BURST =
            RawAnimation.begin().thenPlay("animation.yichederrpg.rift_weapon.burst");
    private static final RawAnimation IMPACT =
            RawAnimation.begin().thenPlay("animation.yichederrpg.rift_weapon.impact");
    private static final RawAnimation VORTEX =
            RawAnimation.begin().thenLoop("animation.yichederrpg.rift_weapon.vortex");
    private static final RawAnimation STAR =
            RawAnimation.begin().thenPlay("animation.yichederrpg.rift_weapon.star");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RiftWeaponEffectEntity(EntityType<? extends RiftWeaponEffectEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public RiftWeaponEffectEntity(Level level, Vec3 pos, int effectType, float yaw, float scale, int lifetimeTicks) {
        this(ModEntities.RIFT_WEAPON_EFFECT.get(), level);
        setPos(pos.x, pos.y, pos.z);
        setYRot(yaw);
        setEffectType(effectType);
        setEffectScale(scale);
        setLifetime(lifetimeTicks);
    }

    public static void spawn(LivingEntity target, int effectType, float scale, int lifetimeTicks) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 pos = target.position().add(0.0D, Math.max(0.05D, target.getBbHeight() * 0.38D), 0.0D);
        float yaw = target.getRandom().nextFloat() * 360.0F;
        level.addFreshEntity(new RiftWeaponEffectEntity(level, pos, effectType, yaw, scale, lifetimeTicks));
    }

    public static void spawnAt(ServerLevel level, Vec3 pos, int effectType, float yaw, float scale, int lifetimeTicks) {
        level.addFreshEntity(new RiftWeaponEffectEntity(level, pos, effectType, yaw, scale, lifetimeTicks));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(EFFECT_TYPE, RIFT_JUDICATOR);
        builder.define(EFFECT_SCALE, 1.0F);
        builder.define(LIFETIME, 24);
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide() && tickCount > getLifetime()) {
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
        return distance < 112.0D * 112.0D;
    }

    public int getEffectType() {
        return entityData.get(EFFECT_TYPE);
    }

    public float getEffectScale() {
        return entityData.get(EFFECT_SCALE);
    }

    private int getLifetime() {
        return entityData.get(LIFETIME);
    }

    private void setEffectType(int effectType) {
        entityData.set(EFFECT_TYPE, Math.max(MIN_EFFECT, Math.min(MAX_EFFECT, effectType)));
    }

    private void setEffectScale(float scale) {
        entityData.set(EFFECT_SCALE, Math.max(0.15F, scale));
    }

    private void setLifetime(int lifetimeTicks) {
        entityData.set(LIFETIME, Math.max(8, lifetimeTicks));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("EffectType", getEffectType());
        output.putFloat("EffectScale", getEffectScale());
        output.putInt("Lifetime", getLifetime());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.getInt("EffectType").ifPresent(this::setEffectType);
        setEffectScale(input.getFloatOr("EffectScale", getEffectScale()));
        input.getInt("Lifetime").ifPresent(this::setLifetime);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0,
                state -> state.setAndContinue(animationFor(getEffectType()))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private static RawAnimation animationFor(int effectType) {
        return switch (effectType) {
            case VOID_FAULT, ABYSS_ECHO, GATEBREAKER, VENOMFANG, BLOODTRACE_MARK, NIGHTCROW_EVADE,
                    APPRENTICE, PYROCORE, FROSTSTAR, BLOODTHORN, MIASMA_VINE -> BURST;
            case STARFALL, JUDGMENT, THUNDERCALL, ASTRAL, FROSTMOON, THUNDERFEATHER, DAWNSTAR -> STAR;
            case TEMPEST, VOID_DRAW -> VORTEX;
            case RIFT_JUDICATOR, BLOODTRACE_BURST, NIGHTCROW_COUNTER, SOULBREAKER, PHANTOM_FANG,
                    SHADOWSTEP -> SLASH;
            default -> IMPACT;
        };
    }
}
