package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.playeranimation.RpgPlayerAnimationBroadcaster;
import com.yichede.yichederrpg.skilltree.SkillTreeRuntimeContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class StaffSpellWindup {
    private static final int DELAY_TICKS = 8;
    private static final int MAGIC_CIRCLE_TICKS = 10;
    private static final double MAGIC_CIRCLE_DISTANCE = 1.25D;
    private static final double MAGIC_CIRCLE_RADIUS = 0.82D;
    private static final ThreadLocal<WindupPose> ACTIVE_RELEASE_POSE = new ThreadLocal<>();

    private static final Set<String> WINDUP_SKILLS = Set.of(
            id("mana_bolt"),
            id("fireball_spell"),
            id("lightning_spell"),
            id("freeze_spell"),
            id("tornado_spell"),
            id("earth_spike"),
            id("furious_thunder"),
            id("blizzard_spell"),
            id("meteor_spell"),
            id("arcane_lance"),
            id("gravity_well")
    );

    private static final Set<String> TARGET_REQUIRED_SKILLS = Set.of(
            id("mana_bolt")
    );

    private StaffSpellWindup() {
    }

    public static boolean shouldDelay(Skill skill) {
        return skill instanceof ActiveSkill && WINDUP_SKILLS.contains(skill.getStringId());
    }

    public static SkillCastResult validateStart(Player player, ActiveSkill skill) {
        if (player == null || skill == null || !TARGET_REQUIRED_SKILLS.contains(skill.getStringId())) {
            return SkillCastResult.success();
        }

        SpellTargeting.SpellHit hit = SpellTargeting.findLookHit(player, skill.getCastRange());
        if (hit.target() == null || !hit.target().isAlive()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.NO_TARGET);
        }
        return SkillCastResult.success();
    }

    public static WindupPose playStart(ServerPlayer player, Skill skill) {
        if (player == null || skill == null) {
            return WindupPose.fallback();
        }
        RpgPlayerAnimationBroadcaster.playSkillAnimation(player, skill.getStringId());
        WindupPose pose = magicCirclePose(player);
        playMagicCircle(player, pose);
        return pose;
    }

    public static void scheduleRelease(ServerPlayer player, ActiveSkill skill, int level, WindupPose pose) {
        if (player == null || skill == null) {
            return;
        }

        ServerLevel serverLevel = player.level();
        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID playerId = player.getUUID();
        String skillId = skill.getStringId();

        SpellAnimationScheduler.schedule(serverLevel.getServer(), DELAY_TICKS, server -> {
            ServerLevel levelRef = server.getLevel(dimension);
            ServerPlayer caster = server.getPlayerList().getPlayer(playerId);
            if (levelRef == null || caster == null || !caster.isAlive()) {
                return;
            }

            SkillCastResult result = SkillTreeRuntimeContext.withSkill(
                    caster,
                    skillId,
                    () -> withReleasePose(pose, () -> skill.cast(caster, level))
            );
            if (!result.isSuccess() && result.message() != null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(caster, result.message(), true);
            }
        });
    }

    public static Optional<WindupPose> currentReleasePose() {
        return Optional.ofNullable(ACTIVE_RELEASE_POSE.get());
    }

    public static WindupPose currentOrMagicCirclePose(Player player) {
        return currentReleasePose().orElseGet(() -> magicCirclePose(player));
    }

    public static WindupPose magicCirclePose(Player player) {
        if (player == null) {
            return WindupPose.fallback();
        }
        Vec3 forward = player.getViewVector(1.0F);
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            forward = forward.normalize();
        }

        Vec3 center = player.getEyePosition()
                .add(forward.scale(MAGIC_CIRCLE_DISTANCE))
                .subtract(0.0D, 0.08D, 0.0D);
        return new WindupPose(center, forward);
    }

    private static <T> T withReleasePose(WindupPose pose, Supplier<T> action) {
        ACTIVE_RELEASE_POSE.set(pose == null ? WindupPose.fallback() : pose);
        try {
            return action.get();
        } finally {
            ACTIVE_RELEASE_POSE.remove();
        }
    }

    private static void playMagicCircle(ServerPlayer player, WindupPose pose) {
        ServerLevel level = player.level();
        Vec3 center = pose.center();
        Vec3 forward = pose.direction();
        Vec3 target = center.add(forward);
        SkillVisualEffects.play(
                level,
                SkillVisualEffects.STAFF_MAGIC_CIRCLE,
                center,
                target,
                MAGIC_CIRCLE_RADIUS,
                1.0F,
                MAGIC_CIRCLE_TICKS
        );
    }

    private static String id(String skillPath) {
        return "yichederrpg:" + skillPath;
    }

    public record WindupPose(Vec3 center, Vec3 direction) {
        private static WindupPose fallback() {
            return new WindupPose(Vec3.ZERO, new Vec3(0.0D, 0.0D, 1.0D));
        }
    }
}
