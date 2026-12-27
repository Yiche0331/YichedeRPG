package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;

import java.util.EnumSet;

public class MonsterRangedAttackGoal extends Goal {
    
    private final Mob mob;
    private final double speedModifier;
    private final int attackIntervalMin;
    private final int attackIntervalMax;
    private final float attackRadiusSqr;
    
    private LivingEntity target;
    private int attackTime = -1;
    private int seeTime;
    private boolean strafingClockwise;
    private boolean strafingBackwards;
    private int strafingTime = -1;
    
    public MonsterRangedAttackGoal(Mob mob, double speedModifier, int attackIntervalMin, int attackIntervalMax, float attackRadius) {
        this.mob = mob;
        this.speedModifier = speedModifier;
        this.attackIntervalMin = attackIntervalMin;
        this.attackIntervalMax = attackIntervalMax;
        this.attackRadiusSqr = attackRadius * attackRadius;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }
    
    @Override
    public boolean canUse() {
        LivingEntity livingTarget = this.mob.getTarget();
        if (livingTarget == null || !livingTarget.isAlive()) {
            return false;
        }
        // Comment removed: encoding was corrupted.
        return isHoldingRangedWeapon();
    }
    
    @Override
    public boolean canContinueToUse() {
        return (this.canUse() || !this.mob.getNavigation().isDone()) && isHoldingRangedWeapon();
    }
    
    @Override
    public void start() {
        super.start();
        this.target = this.mob.getTarget();
    }
    
    @Override
    public void stop() {
        super.stop();
        this.target = null;
        this.seeTime = 0;
        this.attackTime = -1;
        this.mob.stopUsingItem();
    }
    
    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
    
    @Override
    public void tick() {
        LivingEntity currentTarget = this.mob.getTarget();
        if (currentTarget == null) return;
        this.target = currentTarget;
        
        double distSqr = this.mob.distanceToSqr(this.target.getX(), this.target.getY(), this.target.getZ());
        boolean canSee = this.mob.getSensing().hasLineOfSight(this.target);
        boolean hadSight = this.seeTime > 0;
        
        if (canSee != hadSight) {
            this.seeTime = 0;
        }
        
        if (canSee) {
            ++this.seeTime;
        } else {
            --this.seeTime;
        }
        
        // Comment removed: encoding was corrupted.
        if (distSqr <= (double) this.attackRadiusSqr && this.seeTime >= 20) {
            this.mob.getNavigation().stop();
            ++this.strafingTime;
        } else {
            this.mob.getNavigation().moveTo(this.target, this.speedModifier);
            this.strafingTime = -1;
        }
        
        if (this.strafingTime >= 20) {
            if ((double) this.mob.getRandom().nextFloat() < 0.3) {
                this.strafingClockwise = !this.strafingClockwise;
            }
            if ((double) this.mob.getRandom().nextFloat() < 0.3) {
                this.strafingBackwards = !this.strafingBackwards;
            }
            this.strafingTime = 0;
        }
        
        if (this.strafingTime > -1) {
            if (distSqr > (double)(this.attackRadiusSqr * 0.75f)) {
                this.strafingBackwards = false;
            } else if (distSqr < (double)(this.attackRadiusSqr * 0.25f)) {
                this.strafingBackwards = true;
            }
            
            this.mob.getMoveControl().strafe(this.strafingBackwards ? -0.5f : 0.5f, this.strafingClockwise ? 0.5f : -0.5f);
            this.mob.lookAt(this.target, 30.0f, 30.0f);
        } else {
            this.mob.getLookControl().setLookAt(this.target, 30.0f, 30.0f);
        }
        
        ItemStack weapon = this.mob.getMainHandItem();
        if (weapon.getItem() instanceof BowItem) {
            tickBowAttack(canSee, distSqr, weapon);
        } else {
            tickInstantRangedAttack(canSee, distSqr);
        }
    }

    private void tickBowAttack(boolean canSee, double distSqr, ItemStack weapon) {
        if (this.mob.isUsingItem()) {
            if (!canSee && this.seeTime < -60) {
                this.mob.stopUsingItem();
                return;
            }

            int drawTicks = weapon.getUseDuration(this.mob) - this.mob.getUseItemRemainingTicks();
            if (drawTicks >= BowItem.MAX_DRAW_DURATION) {
                this.mob.stopUsingItem();
                performRangedAttack(this.target, BowItem.getPowerForTime(drawTicks));
                resetAttackCooldown();
            }
            return;
        }

        if (--this.attackTime <= 0 && canSee && distSqr <= (double) this.attackRadiusSqr) {
            this.mob.startUsingItem(InteractionHand.MAIN_HAND);
        }
    }

    private void tickInstantRangedAttack(boolean canSee, double distSqr) {
        if (--this.attackTime > 0) {
            return;
        }
        if (!canSee || distSqr > (double) this.attackRadiusSqr) {
            return;
        }

        performRangedAttack(this.target, 1.0F);
        resetAttackCooldown();
    }

    private void resetAttackCooldown() {
        this.attackTime = this.attackIntervalMin + this.mob.getRandom().nextInt(
                Math.max(1, this.attackIntervalMax - this.attackIntervalMin + 1));
    }
    
    private boolean isHoldingRangedWeapon() {
        ItemStack mainHand = this.mob.getMainHandItem();
        return mainHand.getItem() instanceof BowItem || mainHand.getItem() instanceof CrossbowItem;
    }
    
    private void performRangedAttack(LivingEntity target, float power) {
        if (!(this.mob.level() instanceof ServerLevel serverLevel)) return;
        
        ItemStack weapon = this.mob.getMainHandItem();
        ItemStack ammo = new ItemStack(Items.ARROW);
        
        // Comment removed: encoding was corrupted.
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this.mob, ammo, 1.0f, weapon);
        
        // Comment removed: encoding was corrupted.
        if (weapon.getItem() instanceof ProjectileWeaponItem weaponItem) {
            arrow = weaponItem.customArrow(arrow, ammo, weapon);
        }
        
        // Comment removed: encoding was corrupted.
        double dx = target.getX() - this.mob.getX();
        double dy = target.getY(0.3333333333333333) - arrow.getY();
        double dz = target.getZ() - this.mob.getZ();
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);
        
        // Comment removed: encoding was corrupted.
        float inaccuracy = 14 - serverLevel.getDifficulty().getId() * 4;
        arrow.shoot(dx, dy + horizontalDist * 0.2, dz, 1.6f * Math.max(0.1F, power), inaccuracy);
        serverLevel.addFreshEntity(arrow);
        
        // Comment removed: encoding was corrupted.
        this.mob.playSound(SoundEvents.SKELETON_SHOOT, 1.0f,
            1.0f / (this.mob.getRandom().nextFloat() * 0.4f + 0.8f));

        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            YiCheDeRPG.LOGGER.debug("Ranged mob {} attacked {}", this.mob.getName().getString(), target.getName().getString());

        }
    }
}
