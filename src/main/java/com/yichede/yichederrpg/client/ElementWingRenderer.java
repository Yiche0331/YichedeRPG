package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.skill.skills.ElementWingFlightSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class ElementWingRenderer {
    private static final double MAX_DISTANCE_SQR = 80.0D * 80.0D;

    private ElementWingRenderer() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Player localPlayer = minecraft.player;
        if (level == null || localPlayer == null) {
            ElementWingClientData.clear();
            return;
        }

        long time = level.getGameTime();
        for (AbstractClientPlayer player : level.players()) {
            ElementWingFlightSkill.WingType wingType = ElementWingClientData.get(player);
            if (wingType == null || !shouldRender(minecraft, localPlayer, player)) {
                continue;
            }
            renderWings(level, player, wingType, time, localPlayer.distanceToSqr(player));
        }
    }

    private static boolean shouldRender(Minecraft minecraft, Player localPlayer, AbstractClientPlayer player) {
        if (player == localPlayer && minecraft.options.getCameraType().isFirstPerson()) {
            return false;
        }
        if (player.isSpectator() || player.isInvisibleTo(localPlayer)) {
            return false;
        }
        return !player.isRemoved()
                && player.isAlive()
                && localPlayer.distanceToSqr(player) <= MAX_DISTANCE_SQR;
    }

    private static void renderWings(ClientLevel level, AbstractClientPlayer player,
                                    ElementWingFlightSkill.WingType wingType, long time, double distanceSqr) {
        WingParticles particles = particles(wingType);
        boolean crouchingOnGround = isGroundCrouch(level, player);
        double bob = Math.sin(time * 0.18D + player.getId() * 0.37D) * 0.08D;
        double poseScale = 1.0D;
        double spread = player.getDeltaMovement().horizontalDistanceSqr() > 0.0025D ? 1.18D : 1.04D;
        if (crouchingOnGround) {
            spread *= 0.64D;
        }

        Vec3 forward = forward(player);
        Vec3 right = new Vec3(forward.z, 0.0D, -forward.x).normalize();
        Vec3 root = player.position()
                .add(0.0D, player.getBbHeight() * (crouchingOnGround ? 0.38D : 0.54D)
                        + bob * (crouchingOnGround ? 0.08D : 0.55D), 0.0D)
                .subtract(forward.scale(crouchingOnGround ? 0.66D : 0.86D));
        Vec3 drift = forward.scale(-0.010D);
        int renderStep = renderStep(distanceSqr);

        if (crouchingOnGround) {
            if (time % renderStep == 0L) {
                for (int side : new int[]{-1, 1}) {
                    renderFoldedWingSide(level, root, right.scale(side), forward, spread, particles, drift,
                            renderStep == 1);
                }
            }
            renderFoldedWingSparkles(level, root, right, forward, spread, particles, time);
            return;
        }

        if (wingType == ElementWingFlightSkill.WingType.THUNDER) {
            if (time % renderStep == 0L) {
                for (int side : new int[]{-1, 1}) {
                    renderThunderWingSide(level, root, right.scale(side), forward, spread, particles, drift,
                            renderStep == 1, poseScale);
                }
            }
            renderThunderWingSparkles(level, root, right, forward, spread, particles, time, poseScale);
            return;
        }

        if (time % renderStep == 0L) {
            for (int side : new int[]{-1, 1}) {
                renderWingSide(level, root, right.scale(side), forward, spread, particles, drift,
                        renderStep == 1, poseScale);
            }
        }

        renderWingSparkles(level, root, right, forward, spread, particles, time, poseScale);
    }

    private static boolean isGroundCrouch(ClientLevel level, AbstractClientPlayer player) {
        if (!player.isShiftKeyDown()) {
            return false;
        }
        return player.onGround()
                || player.verticalCollisionBelow
                || hasCloseGroundBelow(level, player);
    }

    private static boolean hasCloseGroundBelow(ClientLevel level, AbstractClientPlayer player) {
        double feetY = player.getBoundingBox().minY;
        double halfWidth = player.getBbWidth() * 0.42D;
        double[][] samples = {
                {0.0D, 0.0D},
                {halfWidth, halfWidth},
                {halfWidth, -halfWidth},
                {-halfWidth, halfWidth},
                {-halfWidth, -halfWidth}
        };
        for (double[] sample : samples) {
            for (double offset = 0.06D; offset <= 0.34D; offset += 0.14D) {
                BlockPos pos = BlockPos.containing(player.getX() + sample[0], feetY - offset, player.getZ() + sample[1]);
                if (level.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))
                        && isSolidGround(level, pos)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isSolidGround(ClientLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.getCollisionShape(level, pos).isEmpty();
    }

    private static void renderWingSide(ClientLevel level, Vec3 root, Vec3 side, Vec3 forward,
                                       double spread, WingParticles particles, Vec3 drift, boolean detailed,
                                       double poseScale) {
        Vec3 upper = root.add(side.scale(1.36D * spread)).add(0.0D, 0.96D * poseScale, 0.0D).subtract(forward.scale(0.28D));
        Vec3 middle = root.add(side.scale(2.02D * spread)).add(0.0D, 0.30D * poseScale, 0.0D).subtract(forward.scale(0.48D));
        Vec3 lower = root.add(side.scale(1.50D * spread)).add(0.0D, -0.70D * poseScale, 0.0D).subtract(forward.scale(0.26D));

        line(level, particles.bone(), root, upper, detailed ? 8 : 5, drift);
        line(level, particles.bone(), root, middle, detailed ? 10 : 6, drift);
        line(level, particles.bone(), root, lower, detailed ? 8 : 5, drift);
        line(level, particles.feather(), upper, middle, detailed ? 9 : 5, drift.scale(1.12D));
        line(level, particles.feather(), middle, lower, detailed ? 9 : 5, drift.scale(1.12D));

        int featherCount = detailed ? 9 : 5;
        int featherPoints = detailed ? 5 : 3;
        for (int i = 0; i < featherCount; i++) {
            double t = (i + 1.0D) / (featherCount + 1.0D);
            Vec3 featherRoot = root.lerp(middle, t).add(0.0D, (0.26D - t * 0.44D) * poseScale, 0.0D);
            Vec3 featherTip = upper.lerp(lower, t)
                    .add(side.scale(0.24D + t * 0.36D))
                    .subtract(forward.scale(0.22D + t * 0.12D));
            line(level, particles.feather(), featherRoot, featherTip, featherPoints, drift.scale(1.28D));
        }

        int fillRows = detailed ? 4 : 2;
        for (int i = 0; i < fillRows; i++) {
            double t = (i + 1.0D) / (fillRows + 1.0D);
            Vec3 inner = root.lerp(middle, t * 0.86D).add(0.0D, (0.18D - t * 0.34D) * poseScale, 0.0D);
            Vec3 outer = upper.lerp(lower, t).add(side.scale(0.10D + t * 0.18D)).subtract(forward.scale(0.16D));
            line(level, particles.spark(), inner, outer, detailed ? 4 : 2, drift.scale(1.45D));
        }
    }

    private static void renderFoldedWingSide(ClientLevel level, Vec3 root, Vec3 side, Vec3 forward,
                                             double spread, WingParticles particles, Vec3 drift, boolean detailed) {
        Vec3 shoulder = root.add(side.scale(0.28D * spread)).subtract(forward.scale(0.12D));
        Vec3 upper = root.add(side.scale(0.78D * spread)).add(0.0D, 0.24D, 0.0D).subtract(forward.scale(0.24D));
        Vec3 tip = root.add(side.scale(1.18D * spread)).add(0.0D, -0.08D, 0.0D).subtract(forward.scale(0.38D));
        Vec3 lower = root.add(side.scale(0.78D * spread)).add(0.0D, -0.38D, 0.0D).subtract(forward.scale(0.26D));

        line(level, particles.bone(), shoulder, upper, detailed ? 5 : 3, drift);
        line(level, particles.bone(), shoulder, tip, detailed ? 6 : 4, drift);
        line(level, particles.bone(), shoulder, lower, detailed ? 5 : 3, drift);
        line(level, particles.feather(), upper, tip, detailed ? 5 : 3, drift.scale(1.10D));
        line(level, particles.feather(), tip, lower, detailed ? 5 : 3, drift.scale(1.10D));

        int featherCount = detailed ? 4 : 2;
        for (int i = 0; i < featherCount; i++) {
            double t = (i + 1.0D) / (featherCount + 1.0D);
            Vec3 featherRoot = shoulder.lerp(tip, t * 0.72D).add(0.0D, 0.06D - t * 0.16D, 0.0D);
            Vec3 featherTip = upper.lerp(lower, t)
                    .add(side.scale(0.06D + t * 0.12D))
                    .subtract(forward.scale(0.08D));
            line(level, particles.feather(), featherRoot, featherTip, detailed ? 3 : 2, drift.scale(1.20D));
        }
    }

    private static void renderThunderWingSide(ClientLevel level, Vec3 root, Vec3 side, Vec3 forward,
                                              double spread, WingParticles particles, Vec3 drift, boolean detailed,
                                              double poseScale) {
        RandomSource random = level.getRandom();
        Vec3 shoulder = root.add(side.scale(0.42D * spread)).subtract(forward.scale(0.16D));
        Vec3 upper = root.add(side.scale(1.16D * spread)).add(0.0D, 0.34D * poseScale, 0.0D).subtract(forward.scale(0.34D));
        Vec3 tip = root.add(side.scale(1.82D * spread)).add(0.0D, 0.02D * poseScale, 0.0D).subtract(forward.scale(0.50D));
        Vec3 lower = root.add(side.scale(1.18D * spread)).add(0.0D, -0.36D * poseScale, 0.0D).subtract(forward.scale(0.36D));
        Vec3 inner = root.add(side.scale(0.72D * spread)).add(0.0D, -0.16D * poseScale, 0.0D).subtract(forward.scale(0.26D));

        int mainPoints = detailed ? 6 : 4;
        int edgePoints = detailed ? 5 : 3;
        thunderLine(level, particles.bone(), shoulder, upper, side, forward, mainPoints, 0.050D, drift, random);
        thunderLine(level, particles.bone(), shoulder, tip, side, forward, mainPoints + 1, 0.060D, drift, random);
        thunderLine(level, particles.bone(), shoulder, lower, side, forward, mainPoints, 0.050D, drift, random);
        thunderLine(level, particles.feather(), upper, tip, side, forward, edgePoints, 0.042D, drift.scale(1.08D), random);
        thunderLine(level, particles.feather(), tip, lower, side, forward, edgePoints, 0.042D, drift.scale(1.08D), random);
        thunderLine(level, particles.spark(), inner, tip, side, forward, edgePoints - 1, 0.034D, drift.scale(1.20D), random);

        int branches = detailed ? 4 : 2;
        for (int i = 0; i < branches; i++) {
            double t = (i + 1.0D) / (branches + 1.0D);
            Vec3 branchRoot = shoulder.lerp(tip, t * 0.62D).add(0.0D, (0.10D - t * 0.20D) * poseScale, 0.0D);
            Vec3 branchTip = upper.lerp(lower, t)
                    .add(side.scale(0.12D + t * 0.18D))
                    .subtract(forward.scale(0.08D));
            thunderLine(level, i % 2 == 0 ? particles.spark() : particles.feather(),
                    branchRoot, branchTip, side, forward, detailed ? 3 : 2, 0.030D, drift.scale(1.18D), random);
        }
    }

    private static int renderStep(double distanceSqr) {
        if (distanceSqr > 48.0D * 48.0D) {
            return 4;
        }
        if (distanceSqr > 28.0D * 28.0D) {
            return 2;
        }
        return 1;
    }

    private static void renderWingSparkles(ClientLevel level, Vec3 root, Vec3 right, Vec3 forward,
                                           double spread, WingParticles particles, long time, double poseScale) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 3; i++) {
            int sideSign = random.nextBoolean() ? 1 : -1;
            double lateral = (0.50D + random.nextDouble() * 1.45D) * sideSign * spread;
            double vertical = (-0.42D + random.nextDouble() * 1.25D) * poseScale;
            Vec3 pos = root.add(right.scale(lateral)).add(0.0D, vertical, 0.0D).subtract(forward.scale(0.22D + random.nextDouble() * 0.34D));
            level.addParticle(particles.spark(),
                    pos.x,
                    pos.y,
                    pos.z,
                    -forward.x * 0.018D + randomCentered(random, 0.012D),
                    0.006D + random.nextDouble() * 0.018D,
                    -forward.z * 0.018D + randomCentered(random, 0.012D));
        }

        if (time % 6L == 0L) {
            Vec3 leftTrail = root.subtract(right.scale(0.70D * spread)).subtract(forward.scale(0.46D)).add(0.0D, -0.20D * poseScale, 0.0D);
            Vec3 rightTrail = root.add(right.scale(0.70D * spread)).subtract(forward.scale(0.46D)).add(0.0D, -0.20D * poseScale, 0.0D);
            level.addParticle(particles.spark(), leftTrail.x, leftTrail.y, leftTrail.z, -forward.x * 0.028D, 0.004D, -forward.z * 0.028D);
            level.addParticle(particles.spark(), rightTrail.x, rightTrail.y, rightTrail.z, -forward.x * 0.028D, 0.004D, -forward.z * 0.028D);
        }
    }

    private static void renderFoldedWingSparkles(ClientLevel level, Vec3 root, Vec3 right, Vec3 forward,
                                                 double spread, WingParticles particles, long time) {
        if (time % 4L != 0L) {
            return;
        }
        RandomSource random = level.getRandom();
        int sideSign = random.nextBoolean() ? 1 : -1;
        double lateral = (0.42D + random.nextDouble() * 0.62D) * sideSign * spread;
        double vertical = -0.26D + random.nextDouble() * 0.42D;
        Vec3 pos = root.add(right.scale(lateral))
                .add(0.0D, vertical, 0.0D)
                .subtract(forward.scale(0.24D + random.nextDouble() * 0.20D));
        level.addParticle(particles.spark(),
                pos.x,
                pos.y,
                pos.z,
                -forward.x * 0.010D + randomCentered(random, 0.008D),
                0.002D + random.nextDouble() * 0.006D,
                -forward.z * 0.010D + randomCentered(random, 0.008D));
    }

    private static void renderThunderWingSparkles(ClientLevel level, Vec3 root, Vec3 right, Vec3 forward,
                                                  double spread, WingParticles particles, long time, double poseScale) {
        RandomSource random = level.getRandom();
        if (time % 2L != 0L) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            int sideSign = random.nextBoolean() ? 1 : -1;
            double lateral = (0.86D + random.nextDouble() * 0.72D) * sideSign * spread;
            double vertical = (-0.24D + random.nextDouble() * 0.56D) * poseScale;
            Vec3 pos = root.add(right.scale(lateral))
                    .add(0.0D, vertical, 0.0D)
                    .subtract(forward.scale(0.26D + random.nextDouble() * 0.20D));
            level.addParticle(particles.spark(),
                    pos.x,
                    pos.y,
                    pos.z,
                    -forward.x * 0.014D + randomCentered(random, 0.010D),
                    0.004D + random.nextDouble() * 0.014D,
                    -forward.z * 0.014D + randomCentered(random, 0.010D));
        }

        if (time % 12L == 0L) {
            for (int side : new int[]{-1, 1}) {
                Vec3 arc = root.add(right.scale(side * (1.10D + random.nextDouble() * 0.42D) * spread))
                        .add(0.0D, (-0.16D + random.nextDouble() * 0.34D) * poseScale, 0.0D)
                        .subtract(forward.scale(0.36D));
                level.addParticle(particles.feather(),
                        arc.x,
                        arc.y,
                        arc.z,
                        randomCentered(random, 0.020D),
                        0.006D,
                        randomCentered(random, 0.020D));
            }
        }
    }

    private static void thunderLine(ClientLevel level, ParticleOptions particle, Vec3 from, Vec3 to,
                                    Vec3 side, Vec3 forward, int points, double jitter,
                                    Vec3 velocity, RandomSource random) {
        int count = Math.max(1, points);
        for (int i = 0; i < count; i++) {
            double t = count == 1 ? 0.0D : i / (double) (count - 1);
            Vec3 base = from.lerp(to, t);
            double taper = Math.sin(t * Math.PI);
            Vec3 offset = side.scale(randomCentered(random, jitter * (0.65D + taper)))
                    .add(0.0D, randomCentered(random, jitter * 0.85D), 0.0D)
                    .subtract(forward.scale(random.nextDouble() * jitter * 1.6D));
            Vec3 pos = base.add(offset);
            level.addParticle(particle,
                    pos.x,
                    pos.y,
                    pos.z,
                    velocity.x + randomCentered(random, 0.012D),
                    velocity.y + randomCentered(random, 0.006D),
                    velocity.z + randomCentered(random, 0.012D));
        }
    }

    private static void line(ClientLevel level, ParticleOptions particle, Vec3 from, Vec3 to, int points, Vec3 velocity) {
        for (int i = 0; i < points; i++) {
            double t = points == 1 ? 0.0D : i / (double) (points - 1);
            Vec3 pos = from.lerp(to, t);
            level.addParticle(particle, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
        }
    }

    private static Vec3 forward(AbstractClientPlayer player) {
        double yaw = Math.toRadians(Mth.wrapDegrees(player.getYRot()));
        return new Vec3(-Math.sin(yaw), 0.0D, Math.cos(yaw)).normalize();
    }

    private static WingParticles particles(ElementWingFlightSkill.WingType wingType) {
        return switch (wingType) {
            case WIND -> new WingParticles(
                    ModParticles.RPG_QI_STREAM.get(),
                    ModParticles.RPG_WIND_SLIVER.get(),
                    ModParticles.RPG_LEAF_MOTE.get()
            );
            case SPIRIT_AURA -> new WingParticles(
                    ModParticles.RPG_SPIRIT_VEIN.get(),
                    ModParticles.RPG_QI_STREAM.get(),
                    ModParticles.RPG_SPIRIT_MOTE.get()
            );
            case SHADOW -> new WingParticles(
                    ModParticles.RPG_SPATIAL_RIFT.get(),
                    ModParticles.RPG_SHADOW_WISP.get(),
                    ModParticles.RPG_VOID_MOTE.get()
            );
            case THUNDER -> new WingParticles(
                    ModParticles.RPG_MANA_SPARK.get(),
                    ModParticles.RPG_SPARK.get(),
                    ModParticles.RPG_MANA_SPARK.get()
            );
        };
    }

    private static double randomCentered(RandomSource random, double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }

    private record WingParticles(ParticleOptions bone, ParticleOptions feather, ParticleOptions spark) {
    }
}
