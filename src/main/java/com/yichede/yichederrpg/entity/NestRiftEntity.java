package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.nest.NestEventManager;
import com.yichede.yichederrpg.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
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

public class NestRiftEntity extends Entity implements GeoEntity {
    public static final int MODE_ENTRANCE = 0;
    public static final int MODE_EXIT = 1;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.nest_rift.idle");
    private static final EntityDataAccessor<String> INSTANCE_ID =
            SynchedEntityData.defineId(NestRiftEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(NestRiftEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> UNLOCKED =
            SynchedEntityData.defineId(NestRiftEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public NestRiftEntity(EntityType<? extends NestRiftEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public NestRiftEntity(Level level, Vec3 pos, String instanceId, int mode, boolean unlocked) {
        this(ModEntities.NEST_RIFT.get(), level);
        setPos(pos.x, pos.y, pos.z);
        setInstanceId(instanceId);
        setMode(mode);
        setUnlocked(unlocked);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(INSTANCE_ID, "");
        builder.define(MODE, MODE_ENTRANCE);
        builder.define(UNLOCKED, false);
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide()) {
            NestEventManager.tickRiftEntity(this);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (getMode() == MODE_EXIT) {
                NestEventManager.leaveArena(serverPlayer, getInstanceId());
            } else {
                NestEventManager.handleRiftInteract(serverPlayer, this);
            }
        }
        return level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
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
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }

    public String getInstanceId() {
        return entityData.get(INSTANCE_ID);
    }

    public void setInstanceId(String instanceId) {
        entityData.set(INSTANCE_ID, instanceId == null ? "" : instanceId);
    }

    public int getMode() {
        return entityData.get(MODE);
    }

    public void setMode(int mode) {
        entityData.set(MODE, mode == MODE_EXIT ? MODE_EXIT : MODE_ENTRANCE);
    }

    public boolean isUnlocked() {
        return entityData.get(UNLOCKED);
    }

    public void setUnlocked(boolean unlocked) {
        entityData.set(UNLOCKED, unlocked);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("InstanceId", getInstanceId());
        output.putInt("Mode", getMode());
        output.putBoolean("Unlocked", isUnlocked());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setInstanceId(input.getStringOr("InstanceId", ""));
        setMode(input.getIntOr("Mode", getMode()));
        setUnlocked(input.getBooleanOr("Unlocked", false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
