package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.skill.BindingTrapEffectHandler;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellTargeting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class BindingTrapEntity extends Entity {
    private static final double TRIGGER_RADIUS = 1.15D;
    private static final int ARM_DELAY_TICKS = 8;
    private static final EntityDataAccessor<Integer> SKILL_LEVEL =
            SynchedEntityData.defineId(BindingTrapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> EFFECT_RADIUS =
            SynchedEntityData.defineId(BindingTrapEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> BIND_DURATION =
            SynchedEntityData.defineId(BindingTrapEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFETIME =
            SynchedEntityData.defineId(BindingTrapEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;

    public BindingTrapEntity(EntityType<? extends BindingTrapEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public BindingTrapEntity(Level level, Vec3 pos, Player owner, int skillLevel,
                             double effectRadius, int bindDurationTicks, int lifetimeTicks) {
        this(ModEntities.BINDING_TRAP.get(), level);
        setPos(pos.x, pos.y, pos.z);
        ownerUuid = owner.getUUID();
        setSkillLevel(skillLevel);
        setEffectRadius(effectRadius);
        setBindDuration(bindDurationTicks);
        setLifetime(lifetimeTicks);
    }

    public static void spawn(ServerLevel level, Vec3 pos, Player owner, int skillLevel,
                             double effectRadius, int bindDurationTicks, int lifetimeTicks) {
        level.addFreshEntity(new BindingTrapEntity(level, pos, owner, skillLevel,
                effectRadius, bindDurationTicks, lifetimeTicks));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SKILL_LEVEL, 1);
        builder.define(EFFECT_RADIUS, 3.0F);
        builder.define(BIND_DURATION, 60);
        builder.define(LIFETIME, 260);
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);

        if (level().isClientSide()) {
            renderClientIdle();
            return;
        }

        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (tickCount > getLifetime()) {
            discard();
            return;
        }

        Player owner = ownerUuid == null ? null : serverLevel.getPlayerByUUID(ownerUuid);
        if (owner == null) {
            discard();
            return;
        }
        if (tickCount < ARM_DELAY_TICKS) {
            return;
        }

        LivingEntity trigger = findTriggerTarget(serverLevel, owner);
        if (trigger != null) {
            trigger(serverLevel, owner);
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
        return distance < 72.0D * 72.0D;
    }

    public float getEffectRadius() {
        return entityData.get(EFFECT_RADIUS);
    }

    private int getSkillLevel() {
        return entityData.get(SKILL_LEVEL);
    }

    private int getBindDuration() {
        return entityData.get(BIND_DURATION);
    }

    private int getLifetime() {
        return entityData.get(LIFETIME);
    }

    private void setSkillLevel(int skillLevel) {
        entityData.set(SKILL_LEVEL, Math.max(1, skillLevel));
    }

    private void setEffectRadius(double radius) {
        entityData.set(EFFECT_RADIUS, (float) Math.max(1.0D, radius));
    }

    private void setBindDuration(int ticks) {
        entityData.set(BIND_DURATION, Math.max(20, ticks));
    }

    private void setLifetime(int ticks) {
        entityData.set(LIFETIME, Math.max(80, ticks));
    }

    private LivingEntity findTriggerTarget(ServerLevel level, Player owner) {
        AABB area = getBoundingBox().inflate(TRIGGER_RADIUS, 0.8D, TRIGGER_RADIUS);
        Vec3 center = position();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> SpellTargeting.isValidTarget(entity, owner))) {
            if (SpellArea.horizontalDistance(target.position(), center) <= TRIGGER_RADIUS + target.getBbWidth() * 0.5D) {
                return target;
            }
        }
        return null;
    }

    private void trigger(ServerLevel level, Player owner) {
        Vec3 center = position();
        double radius = getEffectRadius();
        int duration = getBindDuration();
        float damage = damage(owner);

        for (LivingEntity target : SpellArea.livingTargets(level, owner, center, radius, 2.2D)) {
            if (SpellControlHelper.isControlImmune(target)) {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS,
                        Math.max(20, duration / 2), 1, false, true, true));
            } else {
                BindingTrapEffectHandler.applyBind(target, duration);
            }
            SpellDamage.physical(level, owner, target, damage);
        }

        SkillVisualEffects.play(level, SkillVisualEffects.HUNTER_BINDING_TRAP,
                center.add(0.0D, 0.25D, 0.0D), radius, 1.15F, 0);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.75F, 0.85F);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.55F, 0.65F);
        discard();
    }

    private float damage(Player owner) {
        double physicalAttack = RPGSystemAPI.getAttributeAPI()
                .map(api -> api.getAttribute(owner, AttributeTypes.PHYSICAL_ATTACK))
                .orElse(0.0D);
        return (float) Math.max(1.0D, 4 + getSkillLevel() * 2 + physicalAttack * 0.18D);
    }

    private void renderClientIdle() {
        double pulse = 0.42D + Math.sin(tickCount * 0.18D) * 0.04D;
        if (tickCount % 4 == 0) {
            for (int i = 0; i < 2; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0D;
                double distance = pulse + random.nextDouble() * 0.14D;
                level().addParticle(ModParticles.RPG_WEB_THREAD.get(),
                        getX() + Math.cos(angle) * distance,
                        getY() + 0.055D,
                        getZ() + Math.sin(angle) * distance,
                        0.0D, 0.006D, 0.0D);
            }
        }
        if (random.nextInt(7) == 0) {
            level().addParticle(ModParticles.RPG_RUNE_GLYPH.get(),
                    getX() + centeredRandom(0.54D),
                    getY() + 0.095D,
                    getZ() + centeredRandom(0.54D),
                    0.0D, 0.005D, 0.0D);
        }
    }

    private double centeredRandom(double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (ownerUuid != null) {
            output.store("Owner", UUIDUtil.CODEC, ownerUuid);
        }
        output.putInt("SkillLevel", getSkillLevel());
        output.putFloat("EffectRadius", getEffectRadius());
        output.putInt("BindDuration", getBindDuration());
        output.putInt("Lifetime", getLifetime());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        ownerUuid = input.read("Owner", UUIDUtil.CODEC).orElse(ownerUuid);
        input.getInt("SkillLevel").ifPresent(this::setSkillLevel);
        setEffectRadius(input.getFloatOr("EffectRadius", getEffectRadius()));
        input.getInt("BindDuration").ifPresent(this::setBindDuration);
        input.getInt("Lifetime").ifPresent(this::setLifetime);
    }
}
