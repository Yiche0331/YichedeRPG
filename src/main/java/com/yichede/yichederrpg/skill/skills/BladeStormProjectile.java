package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Rotations;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BladeStormProjectile extends ItemEntity {
    
    private static Item getSwordItemByLevel(int level) {
        if (level <= 3) {
            return Items.WOODEN_SWORD;
        } else if (level <= 6) {
            return Items.STONE_SWORD;
        } else if (level <= 9) {
            return Items.IRON_SWORD;
        } else if (level <= 12) {
            return Items.GOLDEN_SWORD;
        } else if (level <= 14) {
            return Items.DIAMOND_SWORD;
        } else {
            return Items.NETHERITE_SWORD;
        }
    }
    
    private final Player shooter;
    private final UUID targetId;
    private LivingEntity cachedTarget;
    private int targetCheckCooldown = 0;
    private final int skillLevel;
    private final double baseDamage;
    private final double detectionRange;
    private final double speed;
    private final double turnRate;
    private int ticksAlive = 0;
    private final int maxTicks;
    private final int delayTicks;
    private boolean hasDealtDamage = false;
    
    // Comment removed: encoding was corrupted.
    private boolean stuck = false;
    private int stuckTime = 0;
    private static final int STUCK_DURATION = 40;
    private static final int STUCK_STAND_MAX_LIFETIME = 100;
    private ArmorStand stuckStand;
    private UUID stuckTargetId;
    private Vec3 stuckOffset;
    private Vec3 stuckBlockPos;
    private int stuckStandLifetime = 0;
    
    // Comment removed: encoding was corrupted.
    private final Set<Integer> hitThisTickEntities = new HashSet<>();
    
    public BladeStormProjectile(ServerLevel level, double x, double y, double z, 
                               Player shooter, LivingEntity target, int skillLevel, double baseDamage, int maxTicks, double speed, int delayTicks) {
        super(level, x, y, z, new ItemStack(getSwordItemByLevel(skillLevel)));
        this.shooter = shooter;
        this.targetId = target.getUUID();
        this.skillLevel = skillLevel;
        this.baseDamage = baseDamage;
        this.detectionRange = 2.25;
        this.maxTicks = maxTicks;
        this.speed = speed;
        this.turnRate = 0.35;
        this.delayTicks = delayTicks;
        
        // Prevent the visual projectile from being picked up.
        this.setPickUpDelay(32767);
        
        // Comment removed: encoding was corrupted.
        this.setNoGravity(true);
    }
    
    @Override
    public void tick() {
        super.tick();
        
        ticksAlive++;

        // Comment removed: encoding was corrupted.
        if (stuckStand != null) {
            stuckStandLifetime++;
            if (stuckStandLifetime > STUCK_STAND_MAX_LIFETIME) {
                cleanupStuckDisplay();
                this.discard();
                return;
            }
        }
        
        // Comment removed: encoding was corrupted.
        if (stuck) {
            stuckTime++;
            // Comment removed: encoding was corrupted.
            this.setDeltaMovement(Vec3.ZERO);
            this.setInvisible(true);

            // Comment removed: encoding was corrupted.
            updateStuckDisplay();
            
            // Comment removed: encoding was corrupted.
            if (stuckTime >= STUCK_DURATION) {
                if (stuckStand != null) {
                    stuckStand.discard();
                }
                this.discard();
            }
            return;
        }
        
        // Comment removed: encoding was corrupted.
        hitThisTickEntities.clear();
        
        // Comment removed: encoding was corrupted.
        if (ticksAlive < delayTicks) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        
        // Comment removed: encoding was corrupted.
        updateHoming();

        // Comment removed: encoding was corrupted.
        detectAndDamage();
        
        // Comment removed: encoding was corrupted.
        if (ticksAlive >= maxTicks) {
            this.discard();
        }
    }
    
    private void updateHoming() {
        // Comment removed: encoding was corrupted.
        if (hasDealtDamage) {
            return;
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            // Comment removed: encoding was corrupted.
            if (cachedTarget == null || !cachedTarget.isAlive() || targetCheckCooldown <= 0) {
                var entity = serverLevel.getEntity(targetId);
                if (entity instanceof LivingEntity target && target.isAlive()) {
                    cachedTarget = target;
                    targetCheckCooldown = 10;
                } else {
                    this.discard();
                    return;
                }
            }
            targetCheckCooldown--;
            
            if (cachedTarget != null) {
                Vec3 desiredDir = cachedTarget.getEyePosition().subtract(this.position()).normalize();
                Vec3 desiredVel = desiredDir.scale(speed);
                Vec3 currentVel = this.getDeltaMovement();
                Vec3 newVel = currentVel.scale(1.0 - turnRate).add(desiredVel.scale(turnRate));
                this.setDeltaMovement(newVel);
            }
        }
    }

    private void detectAndDamage() {
        if (this.level() instanceof ServerLevel serverLevel) {
            // Comment removed: encoding was corrupted.
            if (hasDealtDamage) {
                if (!stuck) {
                    Vec3 start = this.position();
                    Vec3 end = start.add(this.getDeltaMovement());
                    BlockHitResult hitResult = serverLevel.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                    if (hitResult.getType() == HitResult.Type.BLOCK) {
                        stickToBlock(serverLevel, hitResult.getLocation(), this.getDeltaMovement());
                    }
                }
                return;
            }

            // Comment removed: encoding was corrupted.
            if (!hasDealtDamage && cachedTarget != null && cachedTarget.isAlive() && cachedTarget != shooter) {
                double targetDistance = this.position().distanceTo(cachedTarget.position());
                if (targetDistance <= detectionRange + 0.5) {
                    applyDamageOnce(serverLevel, cachedTarget);
                    return;
                }
            }
            
            // Comment removed: encoding was corrupted.
            var nearbyEntities = serverLevel.getEntities(
                this,
                this.getBoundingBox().inflate(detectionRange),
                entity -> entity instanceof LivingEntity && entity != shooter
            );
            
            // Periodic debug output for nearby entities.
                if (com.yichede.yichederrpg.YiCheDeRPG.LOGGER.isDebugEnabled()
                    && ticksAlive % 5 == 0 && !nearbyEntities.isEmpty()) {
                com.yichede.yichederrpg.YiCheDeRPG.LOGGER.debug("[Blade Storm Projectile] Tick: {}, nearby entities: {}",
                    ticksAlive, nearbyEntities.size());
            }
            
            boolean hitEntity = false;
            for (var entity : nearbyEntities) {
                if (entity instanceof LivingEntity livingEntity) {
                    if (hasDealtDamage) {
                        break;
                    }
                    // Comment removed: encoding was corrupted.
                    double distance = this.position().distanceTo(livingEntity.position());
                    
                    // Comment removed: encoding was corrupted.
                    if (distance <= detectionRange && !hitThisTickEntities.contains(livingEntity.getId())) {
                        applyDamageOnce(serverLevel, livingEntity);
                        hitEntity = true;
                        break;
                    }
                }
            }
            
            if (!hitEntity && !stuck) {
                // Comment removed: encoding was corrupted.
                Vec3 start = this.position();
                Vec3 end = start.add(this.getDeltaMovement());
                BlockHitResult hitResult = serverLevel.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                if (hitResult.getType() == HitResult.Type.BLOCK) {
                    stickToBlock(serverLevel, hitResult.getLocation(), this.getDeltaMovement());
                }
            }
        }
    }

    private void applyDamageOnce(ServerLevel serverLevel, LivingEntity livingEntity) {
        if (hasDealtDamage) {
            return;
        }

        // Comment removed: encoding was corrupted.
        float finalDamage = (float) Math.max(0.5, baseDamage);
        float cappedDamage = Math.min(finalDamage, (float) livingEntity.getMaxHealth() * 0.12f);
        finalDamage = Math.max(1.0f, cappedDamage);

        // Comment removed: encoding was corrupted.
        livingEntity.setInvulnerableTime(0);
        livingEntity.hurtTime = 0;

        SpellDamage.physical(serverLevel, shooter, livingEntity, finalDamage, 2);

        // Comment removed: encoding was corrupted.
        if (com.yichede.yichederrpg.YiCheDeRPG.LOGGER.isDebugEnabled()) {
            com.yichede.yichederrpg.YiCheDeRPG.LOGGER.debug("[Blade Storm Projectile] Hit {} for damage: {}",
                livingEntity.getName().getString(), finalDamage);
        }

        // Comment removed: encoding was corrupted.
        hitThisTickEntities.add(livingEntity.getId());
        hasDealtDamage = true;

        // Comment removed: encoding was corrupted.
        double knockbackStrength = 0.3 + skillLevel * 0.05;
        Vec3 knockDir = livingEntity.getEyePosition().subtract(this.position()).normalize();
        RpgDamageBridge.knockback(livingEntity, knockbackStrength, -knockDir.x, -knockDir.z);

        // Comment removed: encoding was corrupted.
        spawnHitParticles(serverLevel, livingEntity);

        // Comment removed: encoding was corrupted.
        this.cachedTarget = null;
        this.targetCheckCooldown = 0;
        this.setNoGravity(false);
        this.setDeltaMovement(0.0, -0.9, 0.0);
    }

    @SuppressWarnings("unused")
    private void stickToEntity(ServerLevel level, LivingEntity target, Vec3 hitPos, Vec3 velocity) {
        stuck = true;
        stuckTime = 0;
        this.setDeltaMovement(Vec3.ZERO);
        this.setInvisible(true);

        stuckTargetId = target.getUUID();
        stuckOffset = hitPos.subtract(target.position());
        stuckBlockPos = null;

        spawnStuckDisplay(level, hitPos, velocity);
    }

    private void stickToBlock(ServerLevel level, Vec3 hitPos, Vec3 velocity) {
        stuck = true;
        stuckTime = 0;
        this.setDeltaMovement(Vec3.ZERO);
        this.setInvisible(true);

        stuckTargetId = null;
        stuckOffset = null;
        stuckBlockPos = hitPos;

        spawnStuckDisplay(level, hitPos, velocity);
    }

    private void spawnStuckDisplay(ServerLevel level, Vec3 pos, Vec3 velocity) {
        if (stuckStand != null) {
            stuckStand.discard();
        }
        stuckStandLifetime = 0;

        ArmorStand stand = new ArmorStand(level, pos.x, pos.y, pos.z);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.setPermanentlyInvulnerable(true);
        stand.setShowArms(true);
        stand.setNoBasePlate(true);
        stand.addTag("yichederrpg_blade_storm_display");

        // Comment removed: encoding was corrupted.
        stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(getSwordItemByLevel(skillLevel)));

        // Rotate the armor stand display to face the projectile velocity.
        Vec3 dir = velocity.lengthSqr() > 1.0e-6 ? velocity.normalize() : new Vec3(0, -1, 0);
        float yaw = (float)(Math.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float)(-Math.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * (180.0 / Math.PI));
        stand.setYRot(yaw);
        stand.setXRot(pitch);
        // Comment removed: encoding was corrupted.
        stand.setRightArmPose(new Rotations(90.0F, 0.0F, 0.0F));

        level.addFreshEntity(stand);
        stuckStand = stand;
        stuckStandLifetime = 0;
    }

    private void updateStuckDisplay() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (stuckStand == null || stuckStand.isRemoved()) {
            return;
        }

        if (stuckTargetId != null) {
            var entity = serverLevel.getEntity(stuckTargetId);
            if (entity instanceof LivingEntity target) {
                Vec3 pos = target.position().add(stuckOffset != null ? stuckOffset : Vec3.ZERO);
                stuckStand.setPos(pos.x, pos.y, pos.z);
            }
        } else if (stuckBlockPos != null) {
            stuckStand.setPos(stuckBlockPos.x, stuckBlockPos.y, stuckBlockPos.z);
        }
    }

    private void cleanupStuckDisplay() {
        if (stuckStand != null && !stuckStand.isRemoved()) {
            stuckStand.discard();
        }
        stuckStand = null;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        cleanupStuckDisplay();
        super.remove(reason);
    }
    
    private void spawnHitParticles(ServerLevel level, LivingEntity target) {
        // Comment removed: encoding was corrupted.
        Vec3 hitPos = target.getEyePosition();
        SkillVisualEffects.play(level, SkillVisualEffects.BLADE_STORM_HIT, hitPos, 0.6D, 1.0F, 0);
    }
}
