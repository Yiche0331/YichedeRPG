package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

public final class WarshipProjectileEntity extends ThrowableItemProjectile implements ItemSupplier {
    private static final EntityDataAccessor<Integer> WEAPON_TYPE =
            SynchedEntityData.defineId(WarshipProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(WarshipProjectileEntity.class, EntityDataSerializers.INT);

    private float damage = 10.0F;
    private int maxLife = 40;
    private int life;
    private UUID sourceShip;

    public WarshipProjectileEntity(EntityType<? extends WarshipProjectileEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public WarshipProjectileEntity(Level level, LivingEntity shooter, SpiritWarshipEntity ship,
                                   WarshipWeaponType type, Vec3 muzzle, Vec3 direction, int targetId) {
        super(WarshipContent.WEAPON_PROJECTILE.get(), shooter, level, new ItemStack(itemFor(type)));
        setWeaponType(type);
        entityData.set(TARGET_ID, targetId);
        damage = type.damage();
        maxLife = type.projectileLifetime();
        sourceShip = ship.getUUID();
        setPos(muzzle.x, muzzle.y, muzzle.z);
        setDeltaMovement(direction.normalize().scale(type.projectileSpeed()).add(ship.lastShipMovement()));
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WEAPON_TYPE, WarshipWeaponType.PULSE_CANNON.ordinal());
        builder.define(TARGET_ID, -1);
    }

    @Override
    protected Item getDefaultItem() {
        return itemFor(weaponType());
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(getDefaultItem());
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            renderTrail();
            super.tick();
            return;
        }
        if (!(level() instanceof ServerLevel serverLevel) || ++life > maxLife) {
            discard();
            return;
        }
        Vec3 motion = getDeltaMovement();
        if (weaponType() == WarshipWeaponType.MISSILE_LAUNCHER) {
            motion = homeMissile(motion);
            setDeltaMovement(motion);
        }
        Vec3 start = position();
        Vec3 end = start.add(motion);
        HitResult hit = findHit(start, end);
        if (hit != null && hit.getType() != HitResult.Type.MISS) {
            end = hit.getLocation();
        }
        setPos(end);
        if (hit instanceof EntityHitResult entityHit) {
            onHitEntity(entityHit);
        } else if (hit instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
            onHitBlock(blockHit);
        }
        if (!isRemoved()) {
            double drag = weaponType() == WarshipWeaponType.MISSILE_LAUNCHER ? 1.0D : 0.995D;
            setDeltaMovement(getDeltaMovement().scale(drag));
        }
    }

    private Vec3 homeMissile(Vec3 current) {
        Entity target = level().getEntity(entityData.get(TARGET_ID));
        if (target == null || !target.isAlive()) {
            return current;
        }
        Vec3 desired = target.getBoundingBox().getCenter().subtract(position());
        if (desired.lengthSqr() < 0.001D) {
            return current;
        }
        double speed = Math.max(0.8D, current.length());
        return current.normalize().scale(0.86D).add(desired.normalize().scale(0.14D))
                .normalize().scale(speed);
    }

    private HitResult findHit(Vec3 start, Vec3 end) {
        BlockHitResult blockHit = level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 clippedEnd = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;
        EntityHitResult entityHit = findEntityHit(start, clippedEnd);
        return entityHit != null ? entityHit
                : blockHit.getType() == HitResult.Type.BLOCK ? blockHit : null;
    }

    private EntityHitResult findEntityHit(Vec3 start, Vec3 end) {
        AABB scan = getBoundingBox().expandTowards(end.subtract(start)).inflate(
                weaponType() == WarshipWeaponType.RAILGUN ? 0.8D : 0.45D);
        Entity closest = null;
        Vec3 closestHit = null;
        double bestDistance = Double.MAX_VALUE;
        Entity owner = getOwner();
        for (Entity candidate : level().getEntities(this, scan, entity ->
                entity.isAlive() && entity.isPickable() && entity != owner
                        && !(entity instanceof WarshipWeaponMountEntity))) {
            if (candidate instanceof SpiritWarshipEntity ship) {
                if (sourceShip != null && sourceShip.equals(ship.getUUID())) {
                    continue;
                }
                Vec3 hullHit = ship.firstHullHit(start, end);
                if (hullHit == null) {
                    continue;
                }
                double distance = start.distanceToSqr(hullHit);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    closest = ship;
                    closestHit = hullHit;
                }
                continue;
            }
            Optional<Vec3> hit = candidate.getBoundingBox().inflate(0.25D).clip(start, end);
            if (hit.isEmpty()) {
                continue;
            }
            double distance = start.distanceToSqr(hit.get());
            if (distance < bestDistance) {
                bestDistance = distance;
                closest = candidate;
                closestHit = hit.get();
            }
        }
        return closest == null ? null : new EntityHitResult(closest, closestHit);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (!(level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity target = result.getEntity();
        if (target instanceof SpiritWarshipEntity ship) {
            ship.applyWeaponDamage(damage, result.getLocation(), weaponType());
        } else {
            Entity owner = getOwner();
            target.setInvulnerableTime(0);
            if (owner instanceof LivingEntity livingOwner) {
                RpgDamageBridge.hurt(target, RpgDamageBridge.mobProjectile(this, livingOwner), damage);
            } else {
                RpgDamageBridge.hurt(target, RpgDamageBridge.thrown(this, owner), damage);
            }
        }
        impact(serverLevel, result.getLocation());
        if (weaponType() == WarshipWeaponType.MISSILE_LAUNCHER) {
            explode(serverLevel, result.getLocation());
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level() instanceof ServerLevel serverLevel) {
            impact(serverLevel, result.getLocation());
            if (weaponType() == WarshipWeaponType.MISSILE_LAUNCHER) {
                explode(serverLevel, result.getLocation());
            }
        }
        discard();
    }

    private void explode(ServerLevel level, Vec3 center) {
        double radius = 4.0D;
        AABB area = new AABB(center, center).inflate(radius);
        for (Entity target : level.getEntities(this, area, entity ->
                entity.isAlive() && entity != getOwner() && !(entity instanceof WarshipWeaponMountEntity))) {
            double distance = Math.sqrt(target.distanceToSqr(center));
            if (distance > radius) {
                continue;
            }
            float splash = (float) (damage * Math.max(0.25D, 1.0D - distance / radius));
            if (target instanceof SpiritWarshipEntity ship) {
                if (sourceShip == null || !sourceShip.equals(ship.getUUID())) {
                    ship.applyWeaponDamage(splash, center, weaponType());
                }
            } else if (getOwner() instanceof LivingEntity livingOwner) {
                RpgDamageBridge.hurt(target, RpgDamageBridge.mobProjectile(this, livingOwner), splash);
            }
        }
        level.sendParticles(ModParticles.RPG_SHOCKWAVE_RING.get(),
                center.x, center.y, center.z, 18, 1.3D, 1.0D, 1.3D, 0.08D);
    }

    private void impact(ServerLevel level, Vec3 center) {
        level.sendParticles(ModParticles.RPG_METAL_SPARK.get(),
                center.x, center.y, center.z, 18, 0.45D, 0.45D, 0.45D, 0.12D);
        level.sendParticles(ModParticles.RPG_IMPACT_DUST.get(),
                center.x, center.y, center.z, 10, 0.55D, 0.45D, 0.55D, 0.04D);
        level.playSound(null, BlockPos.containing(center), SoundEvents.ANVIL_LAND,
                SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    private void renderTrail() {
        Vec3 motion = getDeltaMovement();
        if (motion.lengthSqr() < 0.001D) {
            return;
        }
        Vec3 backward = motion.normalize().scale(-0.08D);
        ParticleOptions particle = switch (weaponType()) {
            case RAILGUN -> ModParticles.RPG_QI_STREAM.get();
            case PULSE_CANNON -> ModParticles.RPG_MANA_SPARK.get();
            case MISSILE_LAUNCHER -> ModParticles.RPG_METEOR_TRAIL.get();
            case POINT_DEFENSE -> ModParticles.RPG_BULLET_SPARK.get();
        };
        int count = weaponType() == WarshipWeaponType.RAILGUN ? 8 : 3;
        for (int i = 0; i < count; i++) {
            level().addAlwaysVisibleParticle(particle, true,
                    getX() + (random.nextDouble() - 0.5D) * 0.15D,
                    getY() + (random.nextDouble() - 0.5D) * 0.15D,
                    getZ() + (random.nextDouble() - 0.5D) * 0.15D,
                    backward.x, backward.y, backward.z);
        }
    }

    public WarshipWeaponType weaponType() {
        int ordinal = Math.clamp(entityData.get(WEAPON_TYPE), 0, WarshipWeaponType.values().length - 1);
        return WarshipWeaponType.values()[ordinal];
    }

    private void setWeaponType(WarshipWeaponType type) {
        entityData.set(WEAPON_TYPE, type.ordinal());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("WeaponType", weaponType().ordinal());
        output.putInt("Target", entityData.get(TARGET_ID));
        output.putFloat("Damage", damage);
        output.putInt("MaxLife", maxLife);
        output.putInt("Life", life);
        if (sourceShip != null) {
            output.putString("SourceShip", sourceShip.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setWeaponType(WarshipWeaponType.values()[Math.clamp(
                input.getIntOr("WeaponType", 0), 0, WarshipWeaponType.values().length - 1)]);
        entityData.set(TARGET_ID, input.getIntOr("Target", -1));
        damage = input.getFloatOr("Damage", damage);
        maxLife = input.getIntOr("MaxLife", maxLife);
        life = input.getIntOr("Life", life);
        String ship = input.getStringOr("SourceShip", "");
        sourceShip = ship.isBlank() ? null : UUID.fromString(ship);
    }

    private static Item itemFor(WarshipWeaponType type) {
        return switch (type) {
            case RAILGUN -> WarshipContent.RAILGUN_SHELL.get();
            case MISSILE_LAUNCHER -> WarshipContent.WARSHIP_MISSILE.get();
            case PULSE_CANNON -> Items.AMETHYST_SHARD;
            case POINT_DEFENSE -> Items.IRON_NUGGET;
        };
    }
}
