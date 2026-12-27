package com.yichede.yichederrpg.warship;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public final class WarshipWeaponMountEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> PARENT_ID =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOCAL_X =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOCAL_Y =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOCAL_Z =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WEAPON_TYPE =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FACING =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COOLDOWN =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AIM_YAW =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> AIM_PITCH =
            SynchedEntityData.defineId(WarshipWeaponMountEntity.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.yichederrpg.warship_weapon.idle");
    private static final RawAnimation FIRE =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warship_weapon.fire");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int missingParentTicks;

    public WarshipWeaponMountEntity(EntityType<? extends WarshipWeaponMountEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public void configure(SpiritWarshipEntity ship, BlockPos localPos,
                          WarshipWeaponType type, Direction facing) {
        entityData.set(PARENT_ID, ship.getId());
        entityData.set(LOCAL_X, localPos.getX());
        entityData.set(LOCAL_Y, localPos.getY());
        entityData.set(LOCAL_Z, localPos.getZ());
        entityData.set(WEAPON_TYPE, type.ordinal());
        entityData.set(FACING, facing.get2DDataValue());
        float yaw = baseWorldYaw(ship);
        entityData.set(AIM_YAW, yaw);
        entityData.set(AIM_PITCH, 0.0F);
        updatePosition(ship);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PARENT_ID, -1);
        builder.define(LOCAL_X, 0);
        builder.define(LOCAL_Y, 0);
        builder.define(LOCAL_Z, 0);
        builder.define(WEAPON_TYPE, WarshipWeaponType.PULSE_CANNON.ordinal());
        builder.define(FACING, Direction.SOUTH.get2DDataValue());
        builder.define(COOLDOWN, 0);
        builder.define(TARGET_ID, -1);
        builder.define(AIM_YAW, 0.0F);
        builder.define(AIM_PITCH, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        SpiritWarshipEntity ship = parentShip();
        if (ship == null) {
            if (!level().isClientSide() && ++missingParentTicks > 40) {
                ejectPassengers();
                discard();
            }
            return;
        }
        missingParentTicks = 0;
        updatePosition(ship);
        if (!level().isClientSide()) {
            if (getFirstPassenger() instanceof ServerPlayer gunner && !ship.canModify(gunner)) {
                gunner.stopRiding();
                gunner.sendSystemMessage(Component.translatable("message.yichederrpg.warship.access_denied"));
                entityData.set(TARGET_ID, -1);
            }
            if (cooldown() > 0) {
                entityData.set(COOLDOWN, cooldown() - 1);
            }
            if (!isVehicle()) {
                entityData.set(AIM_YAW, baseWorldYaw(ship));
                entityData.set(AIM_PITCH, 0.0F);
            }
            Entity target = target();
            if (target == null || !target.isAlive() || target.distanceToSqr(this) > 220.0D * 220.0D) {
                entityData.set(TARGET_ID, -1);
            }
        }
        setYRot(aimYaw());
        setXRot(aimPitch());
    }

    public boolean beginControl(ServerPlayer player) {
        SpiritWarshipEntity ship = parentShip();
        if (ship == null || !ship.canModify(player) || type() == WarshipWeaponType.RAILGUN
                || ship.isDisabled() || isVehicle() || !ship.ensureAwake()) {
            return false;
        }
        if (player.distanceToSqr(this) > 20.0D * 20.0D) {
            return false;
        }
        boolean mounted = player.startRiding(this, true, true);
        if (mounted) {
            player.setYRot(aimYaw());
            player.setXRot(aimPitch());
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.gunner_entered",
                    Component.translatable("block.yichederrpg.warship_" + type().id())));
        }
        return mounted;
    }

    public void updateControl(ServerPlayer player, float yaw, float pitch, boolean fire, boolean lock) {
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch)) return;
        SpiritWarshipEntity ship = parentShip();
        if (player.getVehicle() != this || ship == null || !ship.canModify(player) || !ship.systemsReady()) {
            if (player.getVehicle() == this) {
                player.stopRiding();
            }
            return;
        }
        entityData.set(AIM_YAW, Mth.wrapDegrees(yaw));
        entityData.set(AIM_PITCH, Math.clamp(pitch, -type().maxPitch(), type().maxPitch()));
        if (lock) {
            acquireTarget(player);
        }
        if (fire && cooldown() <= 0) {
            if (ship.fireMountedWeapon(this, player)) {
                entityData.set(COOLDOWN, type().cooldownTicks());
                triggerAnim("main", "fire");
            }
        }
    }

    public void aimRailgun(float pitch) {
        SpiritWarshipEntity ship = parentShip();
        if (!Float.isFinite(pitch) || ship == null || type() != WarshipWeaponType.RAILGUN) {
            return;
        }
        entityData.set(AIM_YAW, baseWorldYaw(ship));
        entityData.set(AIM_PITCH, Math.clamp(pitch, -type().maxPitch(), type().maxPitch()));
    }

    public void playFireAnimation() {
        triggerAnim("main", "fire");
    }

    private void acquireTarget(ServerPlayer player) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(192.0D));
        AABB scan = new AABB(start, end).inflate(4.0D);
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        SpiritWarshipEntity parent = parentShip();
        for (Entity candidate : level().getEntities(this, scan, candidate ->
                candidate.isAlive() && candidate.isPickable()
                        && candidate != player && candidate != parent
                        && !(candidate instanceof WarshipWeaponMountEntity))) {
            Optional<Vec3> hit = candidate.getBoundingBox().inflate(0.8D).clip(start, end);
            if (hit.isEmpty()) {
                continue;
            }
            double distance = start.distanceToSqr(hit.get());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        entityData.set(TARGET_ID, best == null ? -1 : best.getId());
        player.sendSystemMessage(Component.translatable(best == null
                ? "message.yichederrpg.warship.target_none"
                : "message.yichederrpg.warship.target_locked"));
    }

    public Vec3 muzzlePosition() {
        var offset = WarshipAimMath.muzzle(type().muzzleHeight(), type().barrelLength(),
                type().barrelPivotHeight(), type().barrelPivotForward(), aimYaw(), aimPitch());
        return position().add(offset.x(), offset.y(), offset.z());
    }

    public Vec3 aimDirection() {
        double yaw = Math.toRadians(aimYaw());
        double pitch = Math.toRadians(aimPitch());
        double horizontal = Math.cos(pitch);
        return new Vec3(-Math.sin(yaw) * horizontal, -Math.sin(pitch),
                Math.cos(yaw) * horizontal).normalize();
    }

    public WarshipWeaponType type() {
        int ordinal = Math.clamp(entityData.get(WEAPON_TYPE), 0, WarshipWeaponType.values().length - 1);
        return WarshipWeaponType.values()[ordinal];
    }

    public BlockPos localPos() {
        return new BlockPos(entityData.get(LOCAL_X), entityData.get(LOCAL_Y), entityData.get(LOCAL_Z));
    }

    public Direction localFacing() {
        return Direction.from2DDataValue(entityData.get(FACING));
    }

    public int cooldown() {
        return entityData.get(COOLDOWN);
    }

    public int targetId() {
        return entityData.get(TARGET_ID);
    }

    public Entity target() {
        int id = targetId();
        return id < 0 ? null : level().getEntity(id);
    }

    public float aimYaw() {
        return entityData.get(AIM_YAW);
    }

    public float aimPitch() {
        return entityData.get(AIM_PITCH);
    }

    public SpiritWarshipEntity parentShip() {
        return level().getEntity(entityData.get(PARENT_ID)) instanceof SpiritWarshipEntity ship ? ship : null;
    }

    private void updatePosition(SpiritWarshipEntity ship) {
        Vec3 world = ship.localToWorld(Vec3.atBottomCenterOf(localPos()));
        setPos(world.x, world.y, world.z);
    }

    private float baseWorldYaw(SpiritWarshipEntity ship) {
        return ship.heading();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (!hasPassenger(passenger)) {
            return;
        }
        double yaw = Math.toRadians(aimYaw());
        moveFunction.accept(passenger,
                getX() + Math.sin(yaw) * 1.25D,
                getY() + 1.2D,
                getZ() - Math.cos(yaw) * 1.25D);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        SpiritWarshipEntity ship = parentShip();
        return getPassengers().isEmpty() && passenger instanceof Player player
                && type() != WarshipWeaponType.RAILGUN && ship != null && ship.canModify(player);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(Math.max(1.0F, type().width()), Math.max(1.0F, type().height()));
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
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256.0D * 256.0D;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE))
                .triggerableAnim("fire", FIRE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
