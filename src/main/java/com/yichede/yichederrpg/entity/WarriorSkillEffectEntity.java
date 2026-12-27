package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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

public class WarriorSkillEffectEntity extends Entity implements GeoEntity {
    public static final int MIGHTY_STRIKE = 0;
    public static final int SUNDER_SLASH = 1;
    public static final int CHARGE_SLASH = 2;
    public static final int GROUND_CLEAVE = 3;
    public static final int WHIRLWIND_SLASH = 4;
    public static final int BATTLE_CRY = 5;
    public static final int IRONWALL_STANCE = 6;
    public static final int EXECUTE_SLASH = 7;

    private static final EntityDataAccessor<Integer> EFFECT_TYPE =
            SynchedEntityData.defineId(WarriorSkillEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> EFFECT_SCALE =
            SynchedEntityData.defineId(WarriorSkillEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(WarriorSkillEffectEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation SLASH =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warrior.slash");
    private static final RawAnimation SUNDER =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warrior.sunder");
    private static final RawAnimation CHARGE =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warrior.charge");
    private static final RawAnimation GROUND =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warrior.ground");
    private static final RawAnimation WHIRLWIND =
            RawAnimation.begin().thenLoop("animation.yichederrpg.warrior.whirlwind");
    private static final RawAnimation BATTLE =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warrior.battle_cry");
    private static final RawAnimation IRONWALL =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warrior.ironwall");
    private static final RawAnimation EXECUTE =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warrior.execute");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public WarriorSkillEffectEntity(EntityType<? extends WarriorSkillEffectEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public WarriorSkillEffectEntity(Level level, Vec3 pos, int effectType, float yaw, float scale, int lifetimeTicks) {
        this(ModEntities.WARRIOR_SKILL_EFFECT.get(), level);
        setPos(pos.x, pos.y, pos.z);
        setYRot(yaw);
        setEffectType(effectType);
        setEffectScale(scale);
        setLifetime(lifetimeTicks);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(EFFECT_TYPE, MIGHTY_STRIKE);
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
        return distance < 96.0D * 96.0D;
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
        entityData.set(EFFECT_TYPE, Math.max(MIGHTY_STRIKE, Math.min(EXECUTE_SLASH, effectType)));
    }

    private void setEffectScale(float scale) {
        entityData.set(EFFECT_SCALE, Math.max(0.2F, scale));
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
            case SUNDER_SLASH -> SUNDER;
            case CHARGE_SLASH -> CHARGE;
            case GROUND_CLEAVE -> GROUND;
            case WHIRLWIND_SLASH -> WHIRLWIND;
            case BATTLE_CRY -> BATTLE;
            case IRONWALL_STANCE -> IRONWALL;
            case EXECUTE_SLASH -> EXECUTE;
            default -> SLASH;
        };
    }
}
