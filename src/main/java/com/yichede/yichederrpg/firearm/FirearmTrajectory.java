package com.yichede.yichederrpg.firearm;

import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public final class FirearmTrajectory {
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final double MIN_AIM_RANGE = 8.0D;
    private static final MuzzleProfile DEFAULT_MUZZLE = new MuzzleProfile(1.24D, 0.34D, 0.36D);

    private FirearmTrajectory() {
    }

    public static Vec3 muzzle(Player player) {
        return muzzle(player, ItemStack.EMPTY);
    }

    public static Vec3 muzzle(Player player, ItemStack firearmStack) {
        Vec3 look = player.getViewVector(1.0F).normalize();
        Vec3 right = viewRight(player, look);
        Vec3 screenUp = right.cross(look);
        screenUp = screenUp.lengthSqr() < 1.0E-4D ? UP : screenUp.normalize();
        MuzzleProfile profile = profile(firearmStack);
        int side = player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
        Vec3 eye = player.getEyePosition();
        Vec3 desired = eye
                .add(look.scale(profile.forward()))
                .add(right.scale(profile.side() * side))
                .add(screenUp.scale(-profile.down()));
        // Retract the same anchor used by the viewmodel and server before a close sight target.
        desired = FirearmHitGeometry.retract(eye, desired, look, aimPoint(player, MIN_AIM_RANGE));
        return clampBeforeObstruction(player, eye, desired);
    }

    public static Vec3 aimDirection(Player player, Vec3 muzzle, double range) {
        Vec3 target = aimPoint(player, range);
        Vec3 direction = target.subtract(muzzle);
        if (direction.lengthSqr() < 1.0E-4D) {
            return player.getViewVector(1.0F).normalize();
        }
        return direction.normalize();
    }

    public static Vec3 aimPoint(Player player, double range) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0F).normalize();
        double safeRange = Math.max(MIN_AIM_RANGE, range);
        Vec3 end = eye.add(view.scale(safeRange));

        BlockHitResult blockHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 limit = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;
        double maxDistance = eye.distanceToSqr(limit);

        EntityHitResult entityHit = findEntityHit(player, eye, limit, view, maxDistance);
        if (entityHit != null) {
            return entityHit.getLocation();
        }
        return limit;
    }

    private static EntityHitResult findEntityHit(Player player, Vec3 eye, Vec3 end, Vec3 view, double maxDistance) {
        AABB searchBox = player.getBoundingBox().expandTowards(view.scale(eye.distanceTo(end))).inflate(1.0D);
        Entity closestEntity = null;
        Vec3 closestHit = null;
        double closestDistance = maxDistance;

        for (Entity entity : player.level().getEntities(player, searchBox,
                entity -> entity.isAlive() && entity.isPickable() && !entity.isSpectator()
                        && entity.getRootVehicle() != player.getRootVehicle())) {
            Optional<Vec3> hit = FirearmHitGeometry.intersect(entity.getBoundingBox().inflate(0.28D), eye, end);
            if (hit.isEmpty()) {
                continue;
            }
            double distance = eye.distanceToSqr(hit.get());
            if (distance < closestDistance) {
                closestDistance = distance;
                closestEntity = entity;
                closestHit = hit.get();
            }
        }

        return closestEntity == null ? null : new EntityHitResult(closestEntity, closestHit);
    }

    public static Vec3 viewRight(Player player, Vec3 look) {
        Vec3 flatForward = new Vec3(look.x, 0.0D, look.z);
        if (flatForward.lengthSqr() < 1.0E-4D) {
            flatForward = Vec3.directionFromRotation(0.0F, player.getYRot());
        } else {
            flatForward = flatForward.normalize();
        }

        Vec3 right = flatForward.cross(UP);
        return right.lengthSqr() < 1.0E-4D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
    }

    private static Vec3 clampBeforeObstruction(Player player, Vec3 eye, Vec3 desired) {
        BlockHitResult blockHit = player.level().clip(new ClipContext(eye, desired,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 limit = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : desired;
        EntityHitResult entityHit = findEntityHit(player, eye, limit, desired.subtract(eye).normalize(),
                eye.distanceToSqr(limit));
        Vec3 hit = entityHit == null ? limit : entityHit.getLocation();
        if (eye.distanceToSqr(hit) >= eye.distanceToSqr(desired)) {
            return desired;
        }
        Vec3 path = desired.subtract(eye).normalize();
        return eye.add(path.scale(Math.max(0.0D, eye.distanceTo(hit) - 0.08D)));
    }

    public static MuzzleProfile profile(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return DEFAULT_MUZZLE;
        }
        Item item = stack.getItem();
        if (item == FirearmItems.SPIRIT_PISTOL.get()) {
            return new MuzzleProfile(0.98D, 0.34D, 0.38D);
        }
        if (item == FirearmItems.SPIRIT_REVOLVER.get()) {
            return new MuzzleProfile(1.05D, 0.34D, 0.38D);
        }
        if (item == FirearmItems.SPIRIT_SMG.get()) {
            return new MuzzleProfile(1.22D, 0.34D, 0.37D);
        }
        if (item == FirearmItems.SPIRIT_RIFLE.get()) {
            return new MuzzleProfile(1.48D, 0.32D, 0.36D);
        }
        if (item == FirearmItems.SPIRIT_SHOTGUN.get()) {
            return new MuzzleProfile(1.42D, 0.33D, 0.35D);
        }
        if (item == FirearmItems.SPIRIT_SNIPER.get()) {
            return new MuzzleProfile(1.76D, 0.30D, 0.35D);
        }
        if (item == FirearmItems.SPIRIT_GRENADE_LAUNCHER.get()) {
            return new MuzzleProfile(1.34D, 0.35D, 0.34D);
        }
        if (item == FirearmItems.SPIRIT_MACHINE_GUN.get()) {
            return new MuzzleProfile(1.68D, 0.33D, 0.35D);
        }
        if (item == FirearmItems.STARPATH_SPIRIT_GUN.get()) {
            return new MuzzleProfile(1.56D, 0.32D, 0.36D);
        }
        return DEFAULT_MUZZLE;
    }

    public static Vec3 zeroedDirection(Player player, Vec3 muzzle, double speed, double gravity, int life) {
        Vec3 offset = aimPoint(player, speed * life).subtract(muzzle);
        if (offset.dot(player.getViewVector(1.0F)) <= 0.0D) return player.getViewVector(1.0F).normalize();
        double time = FirearmBallistics.flightTime(offset.x * offset.x + offset.z * offset.z,
                offset.y, speed, gravity, life);
        return (time > 0 ? offset.add(0, FirearmBallistics.drop(time, gravity), 0) : offset).normalize();
    }

    public record MuzzleProfile(double forward, double side, double down) {
    }
}
