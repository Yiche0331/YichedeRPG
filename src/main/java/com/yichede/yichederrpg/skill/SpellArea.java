package com.yichede.yichederrpg.skill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class SpellArea {

    public static final int DEFAULT_MAX_TARGETS = 64;

    private SpellArea() {
    }

    public static List<LivingEntity> livingTargets(ServerLevel level, Player caster, Vec3 center,
                                                   double horizontalRadius, double verticalRadius) {
        return livingTargets(level, caster, center, horizontalRadius, verticalRadius, DEFAULT_MAX_TARGETS);
    }

    public static List<LivingEntity> livingTargets(ServerLevel level, Player caster, Vec3 center,
                                                   double horizontalRadius, double verticalRadius,
                                                   int maxTargets) {
        double paddedRadius = horizontalRadius + 1.0D;
        AABB area = new AABB(center, center).inflate(paddedRadius, verticalRadius, paddedRadius);
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> SpellTargeting.isValidTarget(entity, caster))) {
            if (!isWithinHorizontalRadius(target, center, horizontalRadius)) {
                continue;
            }

            targets.add(target);
            if (targets.size() >= maxTargets) {
                break;
            }
        }
        return targets;
    }

    public static List<LivingEntity> livingTargetsInBox(ServerLevel level, Player caster, AABB area) {
        return livingTargetsInBox(level, caster, area, DEFAULT_MAX_TARGETS);
    }

    public static List<LivingEntity> livingTargetsInBox(ServerLevel level, Player caster, AABB area, int maxTargets) {
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> SpellTargeting.isValidTarget(entity, caster))) {
            targets.add(target);
            if (targets.size() >= maxTargets) {
                break;
            }
        }
        return targets;
    }

    public static List<ServerPlayer> playersNear(ServerLevel level, Vec3 center,
                                                 double horizontalRadius, double verticalRadius) {
        return playersNear(level, center, horizontalRadius, verticalRadius, DEFAULT_MAX_TARGETS);
    }

    public static List<ServerPlayer> playersNear(ServerLevel level, Vec3 center,
                                                 double horizontalRadius, double verticalRadius,
                                                 int maxTargets) {
        AABB area = new AABB(center, center).inflate(horizontalRadius, verticalRadius, horizontalRadius);
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area, ServerPlayer::isAlive)) {
            if (horizontalDistanceSqr(player.position(), center) > horizontalRadius * horizontalRadius) {
                continue;
            }

            players.add(player);
            if (players.size() >= maxTargets) {
                break;
            }
        }
        return players;
    }

    public static boolean isWithinHorizontalRadius(LivingEntity target, Vec3 center, double radius) {
        double allowedRadius = radius + target.getBbWidth();
        return horizontalDistanceSqr(target.position(), center) <= allowedRadius * allowedRadius;
    }

    public static double horizontalDistance(Vec3 a, Vec3 b) {
        return Math.sqrt(horizontalDistanceSqr(a, b));
    }

    public static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }
}
