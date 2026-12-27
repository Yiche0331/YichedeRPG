package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.nest.NestEventManager;
import com.yichede.yichederrpg.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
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

public class NestCoreEntity extends Entity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.nest_core.idle");
    private static final EntityDataAccessor<String> INSTANCE_ID =
            SynchedEntityData.defineId(NestCoreEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> HEALTH =
            SynchedEntityData.defineId(NestCoreEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_HEALTH =
            SynchedEntityData.defineId(NestCoreEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VULNERABLE =
            SynchedEntityData.defineId(NestCoreEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public NestCoreEntity(EntityType<? extends NestCoreEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public NestCoreEntity(Level level, Vec3 pos, String instanceId, int maxHealth, boolean vulnerable) {
        this(ModEntities.NEST_CORE.get(), level);
        setPos(pos.x, pos.y, pos.z);
        setInstanceId(instanceId);
        setMaxHealth(maxHealth);
        setHealthValue(maxHealth);
        setVulnerable(vulnerable);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(INSTANCE_ID, "");
        builder.define(HEALTH, 10);
        builder.define(MAX_HEALTH, 10);
        builder.define(VULNERABLE, false);
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide()) {
            NestEventManager.tickCoreEntity(this);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        ServerPlayer attacker = extractPlayer(source);
        return NestEventManager.handleCoreHit(attacker, this);
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }

    public String getInstanceId() {
        return entityData.get(INSTANCE_ID);
    }

    public void setInstanceId(String instanceId) {
        entityData.set(INSTANCE_ID, instanceId == null ? "" : instanceId);
    }

    public int getHealthValue() {
        return entityData.get(HEALTH);
    }

    public void setHealthValue(int health) {
        entityData.set(HEALTH, Math.max(0, health));
    }

    public int getMaxHealthValue() {
        return entityData.get(MAX_HEALTH);
    }

    public void setMaxHealth(int maxHealth) {
        entityData.set(MAX_HEALTH, Math.max(1, maxHealth));
    }

    public boolean isVulnerable() {
        return entityData.get(VULNERABLE);
    }

    public void setVulnerable(boolean vulnerable) {
        entityData.set(VULNERABLE, vulnerable);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("InstanceId", getInstanceId());
        output.putInt("Health", getHealthValue());
        output.putInt("MaxHealth", getMaxHealthValue());
        output.putBoolean("Vulnerable", isVulnerable());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setInstanceId(input.getStringOr("InstanceId", ""));
        setMaxHealth(input.getIntOr("MaxHealth", getMaxHealthValue()));
        setHealthValue(input.getIntOr("Health", getHealthValue()));
        setVulnerable(input.getBooleanOr("Vulnerable", false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private static ServerPlayer extractPlayer(DamageSource source) {
        Player player = extractPlayer(source.getEntity());
        if (player == null) {
            player = extractPlayer(source.getDirectEntity());
        }
        return player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }

    private static Player extractPlayer(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof Projectile projectile) {
            return extractPlayer(projectile.getOwner());
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player owner) {
            return owner;
        }
        return null;
    }
}
