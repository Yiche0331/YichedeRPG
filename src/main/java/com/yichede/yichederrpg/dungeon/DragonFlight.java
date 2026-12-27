package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.mixin.DragonPhaseAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.*;

/**
 * Keep the vanilla phase ids and typed subclasses: the client still sees a regular dragon.
 * Only a bound server dragon gets these instances. No vanilla pathfinder touches node zero.
 */
final class DragonFlight {
    private final DragonBattle battle;
    private final EnderDragon boss;
    private final DragonNavigation nav;

    DragonFlight(DragonBattle battle, EnderDragon boss) {
        this.battle = battle;
        this.boss = boss;
        this.nav = battle.navigation;
    }

    void install() {
        var manager = boss.getPhaseManager();
        var old = manager.getCurrentPhase().getPhase();
        var phases = ((DragonPhaseAccess)manager).yichederrpg$phases();
        if (phases[HOLDING_PATTERN.getId()] instanceof Patrol) return;
        manager.setPhase(HOVERING);
        fill(phases);
        // Transient paths and targets are not serialized. Never carry an old player across a reload.
        manager.setPhase(old == DYING || battle.defeated() ? DYING :
                old == LANDING || old == TAKEOFF || old == LANDING_APPROACH ? old :
                        old == SITTING_SCANNING || old == SITTING_ATTACKING || old == SITTING_FLAMING
                                ? SITTING_SCANNING : HOLDING_PATTERN);
    }

    void fill(DragonPhaseInstance[] phases) {
        phases[HOLDING_PATTERN.getId()] = new Patrol();
        phases[LANDING_APPROACH.getId()] = new Approach();
        phases[LANDING.getId()] = new Land();
        phases[TAKEOFF.getId()] = new Launch();
        phases[STRAFE_PLAYER.getId()] = new Strafe();
        phases[SITTING_SCANNING.getId()] = new Scan();
        phases[CHARGING_PLAYER.getId()] = new Charge();
        phases[DYING.getId()] = new Return();
    }

    private void phase(EnderDragonPhase<?> next) { boss.getPhaseManager().setPhase(next); }
    private boolean reached(Vec3 target, int range) { return boss.distanceToSqr(target) <= range * range; }

    private void strafe(ServerPlayer player) {
        phase(STRAFE_PLAYER);
        boss.getPhaseManager().getPhase(STRAFE_PLAYER).setTarget(player);
    }

    private final class Patrol extends DragonHoldingPatternPhase {
        private int index, age;
        private boolean clockwise;
        private Vec3 waypoint;
        Patrol() { super(DragonFlight.this.boss); }
        @Override public void begin() { waypoint = null; age = 0; }
        @Override public Vec3 getFlyTargetLocation() { return waypoint; }
        @Override public void doServerTick(ServerLevel level) {
            if (!nav.inside(dragon.position())) {
                waypoint = nav.returnPoint(dragon.position());
                age = 0;
                return;
            }
            if (waypoint != null && !reached(waypoint, 10) && ++age < 140
                    && !dragon.horizontalCollision && !dragon.verticalCollision) return;
            int crystals = battle.liveCrystals();
            boolean outer = crystals > 0;
            var random = dragon.getRandom();
            if (waypoint != null) {
                if (random.nextInt(crystals + 3) == 0) { phase(LANDING_APPROACH); return; }
                ServerPlayer player = battle.nearest(level, nav.altar, 128, 128);
                if (player != null && (random.nextInt(crystals + 2) == 0
                        || random.nextInt(2 + (int)(player.distanceToSqr(nav.altar) / 512)) == 0)) {
                    strafe(player); return;
                }
            }
            if (random.nextInt(8) == 0) clockwise = !clockwise;
            index = nav.closest(dragon.position(), outer ? 0 : 12, outer ? 12 : 8);
            index = nav.next(index, clockwise, outer);
            waypoint = nav.node(index).add(0, random.nextDouble() * 12, 0);
            age = 0;
        }
        @Override public void onCrystalDestroyed(EndCrystal crystal, BlockPos pos, DamageSource source, Player player) {
            if (player instanceof ServerPlayer p && battle.target(p)) strafe(p);
        }
    }

    private final class Approach extends DragonLandingApproachPhase {
        private Vec3 waypoint;
        private int stage, age;
        Approach() { super(DragonFlight.this.boss); }
        @Override public void begin() { waypoint = null; stage = age = 0; }
        @Override public Vec3 getFlyTargetLocation() { return waypoint; }
        @Override public void doServerTick(ServerLevel level) {
            if (waypoint == null) {
                ServerPlayer p = battle.nearest(level, nav.altar, 128, 128);
                waypoint = p == null ? nav.node(12) : nav.approach(p.position());
            } else if (reached(waypoint, 10) || ++age > 160) {
                if (stage++ == 0) { waypoint = nav.inner(dragon.position()); age = 0; }
                else phase(LANDING);
            }
        }
    }

    private final class Land extends DragonLandingPhase {
        private int age;
        Land() { super(DragonFlight.this.boss); }
        @Override public void begin() { age = 0; }
        @Override public Vec3 getFlyTargetLocation() { return nav.altar; }
        @Override public void doServerTick(ServerLevel level) {
            if (reached(nav.altar, 1)) {
                dragon.getPhaseManager().getPhase(SITTING_FLAMING).resetFlameCount();
                phase(SITTING_SCANNING);
            } else if (++age > 240) phase(HOLDING_PATTERN);
        }
    }

    private final class Launch extends DragonTakeoffPhase {
        private Vec3 waypoint;
        private int age;
        Launch() { super(DragonFlight.this.boss); }
        @Override public void begin() { waypoint = null; age = 0; }
        @Override public Vec3 getFlyTargetLocation() { return waypoint; }
        @Override public void doServerTick(ServerLevel level) {
            if (waypoint == null) {
                Vec3 look = dragon.getHeadLookVector(1);
                waypoint = nav.opposite(look.x, look.z);
            } else if (!reached(nav.altar, 10) || ++age > 120) phase(HOLDING_PATTERN);
        }
    }

    private final class Scan extends DragonSittingScanningPhase {
        private int age;
        Scan() { super(DragonFlight.this.boss); }
        @Override public void begin() { age = 0; }
        @Override public void doServerTick(ServerLevel level) {
            ++age;
            ServerPlayer p = battle.nearest(level, dragon.position(), 20, 10);
            if (p != null) {
                if (age > 25) { phase(SITTING_ATTACKING); return; }
                Vec3 delta = p.position().subtract(dragon.position());
                float desired = (float)Math.toDegrees(Math.atan2(delta.x, -delta.z));
                dragon.setYRot(dragon.getYRot() + Math.clamp(Mth.wrapDegrees(desired - dragon.getYRot()), -10f, 10f));
            } else if (age >= 100) {
                p = battle.nearest(level, dragon.position(), 150, 128);
                if (p == null) phase(TAKEOFF);
                else {
                    phase(CHARGING_PLAYER);
                    ((Charge)dragon.getPhaseManager().getPhase(CHARGING_PLAYER)).lock(p);
                }
            }
        }
    }

    private final class Charge extends DragonChargePlayerPhase {
        private ServerPlayer victim;
        private int age;
        Charge() { super(DragonFlight.this.boss); }
        @Override public void begin() { super.begin(); age = 0; victim = null; }
        @Override public void end() { victim = null; }
        void lock(ServerPlayer player) { victim = player; setTarget(player.position()); }
        @Override public void doServerTick(ServerLevel level) {
            var target = getFlyTargetLocation();
            if (victim == null || !battle.target(victim) || target == null || !nav.inside(target)
                    || !nav.inside(dragon.position()) || ++age > 180) { phase(HOLDING_PATTERN); return; }
            super.doServerTick(level);
        }
    }

    private final class Strafe extends DragonStrafePlayerPhase {
        private ServerPlayer victim;
        private Vec3 waypoint;
        private int age, ticksVisible;
        Strafe() { super(DragonFlight.this.boss); }
        @Override public void begin() { waypoint = null; age = ticksVisible = 0; victim = null; }
        @Override public void end() { victim = null; }
        @Override public void setTarget(LivingEntity target) {
            victim = target instanceof ServerPlayer p && battle.target(p) ? p : null;
        }
        @Override public Vec3 getFlyTargetLocation() { return waypoint; }
        @Override public void doServerTick(ServerLevel level) {
            var player = victim;
            if (player == null || !battle.target(player) || ++age > 180 || !nav.inside(dragon.position())) {
                phase(HOLDING_PATTERN); return;
            }
            Vec3 aim = player.position().add(0, player.getBbHeight() / 2, 0);
            waypoint = new Vec3(aim.x, Math.min(aim.y + 5, 175), aim.z);
            if (dragon.distanceToSqr(player) >= 4096 || !dragon.hasLineOfSight(player)) {
                ticksVisible = Math.max(0, ticksVisible - 1);
                return;
            }
            double yaw = Math.toRadians(dragon.getYRot());
            Vec3 heading = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
            Vec3 toPlayer = aim.subtract(dragon.position()).multiply(1, 0, 1).normalize();
            if (++ticksVisible < 5 || heading.dot(toPlayer) < Math.cos(Math.toRadians(9.5))) return;
            Vec3 mouth = new Vec3(dragon.head.getX() + heading.x, dragon.head.getY(.5) + .5,
                    dragon.head.getZ() + heading.z);
            if (!nav.inside(mouth)) { phase(HOLDING_PATTERN); return; }
            var ball = new DragonFireball(level, dragon, aim.subtract(mouth));
            ball.snapTo(mouth.x, mouth.y, mouth.z, 0, 0);
            if (!dragon.isSilent()) level.levelEvent(null, 1017, dragon.blockPosition(), 0);
            level.addFreshEntity(ball);
            phase(HOLDING_PATTERN);
        }
    }

    private final class Return extends DragonDeathPhase {
        private int age;
        Return() { super(DragonFlight.this.boss); }
        @Override public void begin() { age = 0; }
        @Override public Vec3 getFlyTargetLocation() { return nav.altar; }
        @Override public void doServerTick(ServerLevel level) {
            // Retain the death animation. An obstruction cannot hold the party forever.
            dragon.setHealth(reached(nav.altar, 10) || ++age > 300 ? 0 : 1);
        }
    }
}
