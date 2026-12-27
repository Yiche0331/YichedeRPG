package com.yichede.yichederrpg.entity;

import java.util.EnumSet;

import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MummyCaptainEntity extends MummyEntity implements RangedAttackMob {
    private static final double STAT_MULTIPLIER = 1.25D;
    private static final double BANDAGE_ATTACK_MIN_DISTANCE_SQR = 16.0D;
    private static final double BANDAGE_ATTACK_MAX_DISTANCE = 7.0D;
    private static final float BANDAGE_PROJECTILE_SPEED = 1.25F;
    private static final float BANDAGE_PROJECTILE_INACCURACY = 5.0F;

    public MummyCaptainEntity(EntityType<? extends Husk> type, Level level) {
        super(type, level);
        this.xpReward = 13;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new BandageAttackGoal(this, 1.0D, 45, (float) BANDAGE_ATTACK_MAX_DISTANCE));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 35.0D * STAT_MULTIPLIER)
                .add(Attributes.ATTACK_DAMAGE, 5.0D * STAT_MULTIPLIER)
                .add(Attributes.MOVEMENT_SPEED, 0.14D * STAT_MULTIPLIER)
                .add(Attributes.FOLLOW_RANGE, 32.0D * STAT_MULTIPLIER)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.25D * STAT_MULTIPLIER);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        BandageProjectileEntity bandage = new BandageProjectileEntity(this.level(), this);
        bandage.setPos(this.getX(), this.getY(0.62D), this.getZ());
        double dx = target.getX() - bandage.getX();
        double dy = target.getY(0.45D) - bandage.getY();
        double dz = target.getZ() - bandage.getZ();
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        bandage.shoot(dx, dy + horizontalDistance * 0.12D, dz, BANDAGE_PROJECTILE_SPEED, BANDAGE_PROJECTILE_INACCURACY);
        this.level().addFreshEntity(bandage);
        this.level().playSound(null, this.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.9F, 0.75F);
        if (this.level() instanceof ServerLevel serverLevel) {
            Vec3 start = new Vec3(this.getX(), this.getY(0.62D), this.getZ());
            Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.MUMMY_CAPTAIN_BANDAGE_THROW, start, end, 1.0D);
        }
        this.triggerAnim("main", "attack");
    }

    private static class BandageAttackGoal extends Goal {
        private final MummyCaptainEntity mob;
        private final double speedModifier;
        private final int attackInterval;
        private final float attackRadius;
        private final float attackRadiusSqr;
        private LivingEntity target;
        private int attackTime = -1;
        private int seeTime;

        private BandageAttackGoal(MummyCaptainEntity mob, double speedModifier, int attackInterval, float attackRadius) {
            this.mob = mob;
            this.speedModifier = speedModifier;
            this.attackInterval = attackInterval;
            this.attackRadius = attackRadius;
            this.attackRadiusSqr = attackRadius * attackRadius;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity livingTarget = this.mob.getTarget();
            if (livingTarget == null || !livingTarget.isAlive()) {
                return false;
            }
            double distanceSqr = this.mob.distanceToSqr(livingTarget);
            if (distanceSqr < BANDAGE_ATTACK_MIN_DISTANCE_SQR || distanceSqr > this.attackRadiusSqr) {
                return false;
            }
            this.target = livingTarget;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.target == null || !this.target.isAlive()) {
                return false;
            }
            double distanceSqr = this.mob.distanceToSqr(this.target);
            return distanceSqr >= BANDAGE_ATTACK_MIN_DISTANCE_SQR && (distanceSqr <= this.attackRadiusSqr || !this.mob.getNavigation().isDone());
        }

        @Override
        public void stop() {
            this.target = null;
            this.seeTime = 0;
            this.attackTime = -1;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (this.target == null) {
                return;
            }
            double distanceSqr = this.mob.distanceToSqr(this.target);
            boolean hasLineOfSight = this.mob.getSensing().hasLineOfSight(this.target);
            if (hasLineOfSight) {
                this.seeTime++;
            } else {
                this.seeTime = 0;
            }

            if (distanceSqr <= this.attackRadiusSqr && this.seeTime >= 5) {
                this.mob.getNavigation().stop();
            } else {
                this.mob.getNavigation().moveTo(this.target, this.speedModifier);
            }

            this.mob.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            if (--this.attackTime == 0) {
                if (!hasLineOfSight || distanceSqr > this.attackRadiusSqr) {
                    return;
                }
                float distanceFactor = (float) Math.sqrt(distanceSqr) / this.attackRadius;
                this.mob.performRangedAttack(this.target, Math.clamp(distanceFactor, 0.1F, 1.0F));
                this.attackTime = this.attackInterval;
            } else if (this.attackTime < 0) {
                this.attackTime = this.attackInterval / 2;
            }
        }
    }
}
