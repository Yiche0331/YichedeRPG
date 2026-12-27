package com.yichede.yichederrpg.firearm.entity;

import com.yichede.yichederrpg.debug.RpgPerformance;
import com.yichede.yichederrpg.firearm.registry.FirearmEntities;
import com.yichede.yichederrpg.firearm.FirearmDamage;
import com.yichede.yichederrpg.firearm.FirearmHitGeometry;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class FirearmBulletEntity extends ThrowableItemProjectile implements ItemSupplier {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Float> FLIGHT_GRAVITY =
            net.minecraft.network.syncher.SynchedEntityData.defineId(FirearmBulletEntity.class, net.minecraft.network.syncher.EntityDataSerializers.FLOAT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Float> BLAST_RADIUS =
            net.minecraft.network.syncher.SynchedEntityData.defineId(FirearmBulletEntity.class, net.minecraft.network.syncher.EntityDataSerializers.FLOAT);

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLIGHT_GRAVITY, 0.01F);
        builder.define(BLAST_RADIUS, 0.0F);
    }

    private void syncFlightData() {
        entityData.set(FLIGHT_GRAVITY, gravity);
        entityData.set(BLAST_RADIUS, explosionRadius);
    }

    private float damage = 6.0F;
    private float gravity = 0.01F;
    private int maxLifeTicks = 40;
    private int pierce;
    private int ticksAlive;
    private String ammoItemId = "";
    private float explosionRadius;
    private float headshotMultiplier = 1.0F;
    private float explosionDamageMultiplier = 1.0F;
    private boolean safeSplash;
    private float growthPerPellet = 1.0F;
    private float impactMultiplier = 1.0F;
    private final Set<Integer> hitEntityIds = new HashSet<>();

    public FirearmBulletEntity(EntityType<? extends FirearmBulletEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public FirearmBulletEntity(Level level, LivingEntity shooter, float damage, float gravity,
                               int maxLifeTicks, int pierce, String ammoItemId) {
        this(level, shooter, damage, gravity, maxLifeTicks, pierce, ammoItemId, 0.0F);
    }

    public FirearmBulletEntity(Level level, LivingEntity shooter, float damage, float gravity,
                               int maxLifeTicks, int pierce, String ammoItemId, float explosionRadius) {
        this(level, shooter, damage, gravity, maxLifeTicks, pierce, ammoItemId, explosionRadius, 1.0F);
    }

    public FirearmBulletEntity(Level level, LivingEntity shooter, float damage, float gravity,
                               int maxLifeTicks, int pierce, String ammoItemId, float explosionRadius,
                               float headshotMultiplier) {
        this(level, shooter, damage, gravity, maxLifeTicks, pierce, ammoItemId, explosionRadius,
                headshotMultiplier, 1.0F, false);
    }

    public FirearmBulletEntity(Level level, LivingEntity shooter, float damage, float gravity,
                               int maxLifeTicks, int pierce, String ammoItemId, float explosionRadius,
                               float headshotMultiplier, float explosionDamageMultiplier, boolean safeSplash) {
        super(FirearmEntities.FIREARM_BULLET.get(), shooter, level, new ItemStack(FirearmItems.SPIRIT_BULLET.get()));
        this.damage = damage;
        this.gravity = gravity;
        this.maxLifeTicks = maxLifeTicks;
        this.pierce = pierce;
        this.ammoItemId = ammoItemId == null ? "" : ammoItemId;
        this.explosionRadius = Math.max(0.0F, explosionRadius);
        this.headshotMultiplier = Math.max(1.0F, headshotMultiplier);
        this.explosionDamageMultiplier = Math.max(0.0F, explosionDamageMultiplier);
        this.safeSplash = safeSplash;
        syncFlightData();
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return FirearmItems.SPIRIT_BULLET.get();
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(getDefaultItem());
    }

    public String ammoItemId() {
        return ammoItemId;
    }

    public void setGrowthPerPellet(float value) {
        growthPerPellet = Float.isFinite(value) ? Math.max(0.0F, value) : 1.0F;
    }

    public float growthMultiplier() {
        return growthPerPellet * impactMultiplier;
    }

    public float explosionRadius() {
        return entityData.get(BLAST_RADIUS);
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            // Do not run vanilla throwable drag/collision on the visual client copy.
            baseTick();
            Vec3 motion = getDeltaMovement();
            setPos(position().add(motion));
            setDeltaMovement(motion.add(0.0D, -entityData.get(FLIGHT_GRAVITY), 0.0D));
            updateRotation();
            return;
        }

        try (var timing = RpgPerformance.BULLETS.sample()) {
            baseTick();
            ServerLevel serverLevel = (ServerLevel) level();
            ticksAlive++;
            if (ticksAlive > maxLifeTicks || isInWater()) {
                discard();
                return;
            }

            Vec3 start = position();
            Vec3 motion = getDeltaMovement();
            Vec3 end = start.add(motion);
            Vec3 cursor = start;
            // Preserve this tick's complete segment through pierced targets, including a wall behind them.
            // Every entity hit is recorded before the next sweep, so even overlapping boxes make progress.
            for (int hits = 0; hits < 64 && !isRemoved(); hits++) {
                HitResult hit = findHit(cursor, end);
                if (hit == null || hit.getType() == HitResult.Type.MISS) {
                    setPos(end);
                    break;
                }
                setPos(hit.getLocation());
                if (hit instanceof EntityHitResult entityHit) onHitEntity(entityHit);
                else if (hit instanceof BlockHitResult blockHit) onHitBlock(blockHit);
                cursor = hit.getLocation();
                if (hits == 63 && !isRemoved()) discard(); // Bound work in pathological entity piles.
            }
            Vec3 visualEnd = position();
            if (start.distanceToSqr(visualEnd) > 0.0025D) {
                com.yichede.yichederrpg.effect.CombatVisuals.trail(serverLevel, start, visualEnd);
            }

            if (!isRemoved()) {
                setDeltaMovement(motion.add(0.0D, -gravity, 0.0D));
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity entity = result.getEntity();
        if (hitEntityIds.contains(entity.getId())) {
            return;
        }
        hitEntityIds.add(entity.getId());

        if (!(level() instanceof ServerLevel level) || !(entity instanceof LivingEntity target)) {
            return;
        }
        Entity owner = getOwner();
        if (owner == target || !target.isAlive()) {
            return;
        }

        boolean headshot = isHeadshot(target, result.getLocation()) && headshotMultiplier > 1.0F && explosionRadius <= 0.0F;
        impactMultiplier = headshot ? headshotMultiplier : 1.0F;
        float finalDamage = Math.max(0.01F, damage * impactMultiplier);
        boolean hurt = RpgDamageBridge.hurt(target, FirearmDamage.source(this, owner), finalDamage);
        if (hurt) {
            Vec3 center = headshot
                    ? result.getLocation()
                    : target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
            SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT,
                    center, headshot ? Math.max(0.9D, target.getBbWidth() * 1.25D) : Math.max(0.65D, target.getBbWidth()),
                    headshot ? 1.05F : 0.72F, 0);
            level.playSound(null, target.blockPosition(), SoundEvents.COPPER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.55F, 1.35F);
            if (headshot) {
                level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT,
                        SoundSource.PLAYERS, 0.85F, 1.45F);
                level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 0.45F, 1.82F);
            }
        }

        if (explosionRadius > 0.0F) {
            explodeAt(level, result.getLocation(), target);
            discard();
            return;
        }

        if (pierce <= 0) {
            discard();
        } else {
            pierce--;
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level() instanceof ServerLevel level) {
            if (explosionRadius > 0.0F) {
                // Start exposure rays outside the struck surface, not inside the solid block.
                var face = result.getDirection();
                explodeAt(level, result.getLocation().add(face.getStepX() * 0.03D,
                        face.getStepY() * 0.03D, face.getStepZ() * 0.03D), null);
            } else {
                SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT,
                        result.getLocation(), 0.55D, 0.62F, 0);
                level.playSound(null, result.getBlockPos(), SoundEvents.COPPER.hitSound().orElseThrow().value(), SoundSource.PLAYERS, 0.35F, 1.6F);
            }
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Damage", damage);
        output.putFloat("Gravity", gravity);
        output.putInt("MaxLife", maxLifeTicks);
        output.putInt("Pierce", pierce);
        output.putInt("TicksAlive", ticksAlive);
        output.putString("AmmoItemId", ammoItemId);
        output.putFloat("ExplosionRadius", explosionRadius);
        output.putFloat("HeadshotMultiplier", headshotMultiplier);
        output.putFloat("ExplosionDamageMultiplier", explosionDamageMultiplier);
        output.putBoolean("SafeSplash", safeSplash);
        output.putFloat("GrowthPerPellet", growthPerPellet);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        damage = input.getFloatOr("Damage", damage);
        gravity = input.getFloatOr("Gravity", gravity);
        maxLifeTicks = Math.max(1, input.getIntOr("MaxLife", maxLifeTicks));
        pierce = Math.max(0, input.getIntOr("Pierce", pierce));
        ticksAlive = Math.max(0, input.getIntOr("TicksAlive", ticksAlive));
        ammoItemId = input.getStringOr("AmmoItemId", ammoItemId);
        explosionRadius = Math.max(0.0F, input.getFloatOr("ExplosionRadius", explosionRadius));
        headshotMultiplier = Math.max(1.0F, input.getFloatOr("HeadshotMultiplier", headshotMultiplier));
        explosionDamageMultiplier = Math.max(0.0F,
                input.getFloatOr("ExplosionDamageMultiplier", explosionDamageMultiplier));
        safeSplash = input.getBooleanOr("SafeSplash", safeSplash);
        setGrowthPerPellet(input.getFloatOr("GrowthPerPellet", 1.0F));
        syncFlightData();
    }

    private static boolean isHeadshot(LivingEntity target, Vec3 hitLocation) {
        AABB box = target.getBoundingBox();
        double headBottom = Math.max(box.minY + target.getBbHeight() * 0.72D,
                target.getEyeY() - Math.min(0.35D, target.getBbHeight() * 0.22D));
        return hitLocation.y >= headBottom && hitLocation.y <= box.maxY + 0.18D;
    }

    private HitResult findHit(Vec3 start, Vec3 end) {
        BlockHitResult blockHit = level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 clippedEnd = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;

        EntityHitResult entityHit = findEntityHit(start, clippedEnd);
        if (entityHit != null) {
            return entityHit;
        }
        return blockHit.getType() == HitResult.Type.BLOCK ? blockHit : null;
    }

    private EntityHitResult findEntityHit(Vec3 start, Vec3 end) {
        AABB scanBox = getBoundingBox().expandTowards(end.subtract(start)).inflate(0.45D);
        Entity closestEntity = null;
        Vec3 closestHit = null;
        double closestDistance = Double.MAX_VALUE;
        Entity owner = getOwner();

        for (Entity entity : level().getEntities(this, scanBox, entity ->
                entity.isAlive()
                        && entity.isPickable()
                        && !entity.isSpectator()
                        && entity != owner
                        && (owner == null || entity.getRootVehicle() != owner.getRootVehicle())
                        && !hitEntityIds.contains(entity.getId()))) {
            Optional<Vec3> hit = FirearmHitGeometry.intersect(entity.getBoundingBox().inflate(0.28D), start, end);
            if (hit.isEmpty()) {
                continue;
            }
            double distance = start.distanceToSqr(hit.get());
            if (distance < closestDistance) {
                closestDistance = distance;
                closestEntity = entity;
                closestHit = hit.get();
            }
        }

        return closestEntity == null ? null : new EntityHitResult(closestEntity, closestHit);
    }

    private void explodeAt(ServerLevel level, Vec3 center, @Nullable LivingEntity directTarget) {
        SkillVisualEffects.play(level, SkillVisualEffects.SPIRIT_GUNNER_GRENADE_BLAST,
                center, explosionRadius, 0.95F, 0);
        level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.PLAYERS, 0.82F, 1.25F);

        AABB area = new AABB(center, center).inflate(explosionRadius, explosionRadius * 0.72D, explosionRadius);
        Entity owner = getOwner();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (target == owner || target == directTarget) {
                continue;
            }
            if (safeSplash && owner instanceof LivingEntity livingOwner && livingOwner.isAlliedTo(target)) {
                continue;
            }
            double distance = Math.sqrt(target.distanceToSqr(center));
            if (distance > explosionRadius + target.getBbWidth()) {
                continue;
            }
            float falloff = (float) Math.max(0.35D, 1.0D - distance / Math.max(0.1D, explosionRadius));
            float exposure = FirearmHitGeometry.exposure(target.getBoundingBox(), sample ->
                    level.clip(new ClipContext(center, sample, ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS);
            if (exposure <= 0.0F) continue;
            impactMultiplier = explosionDamageMultiplier * falloff * exposure;
            if (impactMultiplier <= 0.0F) continue;
            float splashDamage = damage * impactMultiplier;
            RpgDamageBridge.hurt(target, FirearmDamage.source(this, owner), splashDamage);
        }
        impactMultiplier = 1.0F;
    }
}
