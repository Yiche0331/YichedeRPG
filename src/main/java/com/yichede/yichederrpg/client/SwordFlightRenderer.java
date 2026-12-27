package com.yichede.yichederrpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class SwordFlightRenderer {
    private static final double MAX_DISTANCE_SQR = 96.0D * 96.0D;
    private static final float SWORD_MODEL_SCALE_X = 7.60F;
    private static final float SWORD_MODEL_SCALE_Y = 6.20F;
    private static final float SWORD_MODEL_SCALE_Z = 6.20F;
    private static final float FIRST_PERSON_SCALE_MULTIPLIER = 0.72F;
    private static final double SWORD_MODEL_Y_OFFSET = -0.18D;
    private static final double FIRST_PERSON_MODEL_Y_OFFSET = -0.36D;
    private static final float SWORD_TIP_FORWARD_OFFSET = -45.0F;
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final DustParticleOptions AURA_DUST =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.45F, 0.92F, 1.0F) & 0xFFFFFF, 1.08F);
    private static final DustParticleOptions EDGE_DUST =
            new DustParticleOptions(net.minecraft.util.ARGB.colorFromFloat(1.0F, 0.95F, 0.86F, 0.45F) & 0xFFFFFF, 0.82F);

    private SwordFlightRenderer() {
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player localPlayer = mc.player;
        if (level == null || localPlayer == null) {
            SwordFlightClientData.clear();
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        for (AbstractClientPlayer player : level.players()) {
            if (!shouldRender(localPlayer, player)) {
                continue;
            }
            renderSword(mc, event, poseStack, player, camera, partialTick, level.getGameTime());
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player localPlayer = mc.player;
        if (level == null || localPlayer == null) {
            SwordFlightClientData.clear();
            return;
        }

        long time = level.getGameTime();
        for (AbstractClientPlayer player : level.players()) {
            if (!shouldRender(localPlayer, player)) {
                continue;
            }
            renderAuraParticles(level, player, time);
        }
    }

    private static boolean shouldRender(Player localPlayer, AbstractClientPlayer player) {
        if (!SwordFlightClientData.isActive(player)) {
            return false;
        }
        if (player.isSpectator() || player.isInvisibleTo(localPlayer)) {
            return false;
        }
        return !player.isRemoved() && player.isAlive() && localPlayer.distanceToSqr(player) <= MAX_DISTANCE_SQR;
    }

    private static void renderSword(Minecraft mc, SubmitCustomGeometryEvent event, PoseStack poseStack,
                                    AbstractClientPlayer player, Vec3 camera, float partialTick, long gameTime) {
        boolean localFirstPerson = player == mc.player && mc.options.getCameraType().isFirstPerson();
        double x = Mth.lerp(partialTick, player.xOld, player.getX()) - camera.x;
        double yOffset = localFirstPerson ? FIRST_PERSON_MODEL_Y_OFFSET : SWORD_MODEL_Y_OFFSET;
        double y = Mth.lerp(partialTick, player.yOld, player.getY()) - camera.y + yOffset;
        double z = Mth.lerp(partialTick, player.zOld, player.getZ()) - camera.z;
        float yaw = movementYaw(player, partialTick);
        float bob = (float) Math.sin((gameTime + partialTick) * 0.18D) * 0.035F;
        float scaleMultiplier = localFirstPerson ? FIRST_PERSON_SCALE_MULTIPLIER : 1.0F;

        poseStack.pushPose();
        poseStack.translate(x, y + bob, z);
        poseStack.rotateDegrees(Axis.YP, SWORD_TIP_FORWARD_OFFSET - yaw);
        poseStack.rotateDegrees(Axis.XP, 90.0F);
        poseStack.scale(
                SWORD_MODEL_SCALE_X * scaleMultiplier,
                SWORD_MODEL_SCALE_Y * scaleMultiplier,
                SWORD_MODEL_SCALE_Z * scaleMultiplier
        );
        ItemStackRenderState renderState = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(renderState, swordStack(), ItemDisplayContext.GROUND,
                player.level(), player, player.getId() + ItemDisplayContext.GROUND.ordinal());
        renderState.submit(poseStack, event.getSubmitNodeCollector(), FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    private static float movementYaw(AbstractClientPlayer player, float partialTick) {
        double dx = player.getX() - player.xOld;
        double dz = player.getZ() - player.zOld;
        if (dx * dx + dz * dz < 0.0004D) {
            Vec3 velocity = player.getDeltaMovement();
            dx = velocity.x;
            dz = velocity.z;
        }
        if (dx * dx + dz * dz < 0.0004D) {
            return Mth.lerp(partialTick, player.yRotO, player.getYRot());
        }
        return (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
    }

    private static void renderAuraParticles(ClientLevel level, AbstractClientPlayer player, long time) {
        RandomSource random = level.getRandom();
        double baseY = player.getY() + 0.04D;
        double spin = time * 0.16D + Math.floorMod(player.getUUID().hashCode(), 360) * 0.01D;
        for (int i = 0; i < 6; i++) {
            double angle = spin + Math.PI * 2.0D * i / 6.0D;
            double radius = 0.72D + Math.sin(time * 0.10D + i) * 0.05D;
            level.addParticle(AURA_DUST,
                    player.getX() + Math.cos(angle) * radius,
                    baseY + 0.05D,
                    player.getZ() + Math.sin(angle) * radius,
                    -Math.sin(angle) * 0.006D,
                    0.006D,
                    Math.cos(angle) * 0.006D);
        }
        if (time % 4L == 0L) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.35D + random.nextDouble() * 0.55D;
            level.addParticle(EDGE_DUST,
                    player.getX() + Math.cos(angle) * radius,
                    baseY + 0.08D + random.nextDouble() * 0.22D,
                    player.getZ() + Math.sin(angle) * radius,
                    0.0D,
                    0.018D,
                    0.0D);
        }
        if (time % 9L == 0L) {
            level.addParticle(ParticleTypes.END_ROD,
                    player.getX() + randomCentered(random, 0.85D),
                    baseY + 0.20D,
                    player.getZ() + randomCentered(random, 0.85D),
                    0.0D,
                    0.026D,
                    0.0D);
        }
    }

    private static ItemStack swordStack() {
        return new ItemStack(ModItems.RIFT_JUDICATOR.get());
    }

    private static double randomCentered(RandomSource random, double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }
}
