package com.yichede.yichederrpg.hubraid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Matrix4f;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class HubRaidShieldRenderer {
    private static final int LIGHT_BLUE = 0x8FE9FF;
    private static final int ICE_WHITE = 0xF2FFFF;
    private static final int DAMAGE_VIOLET = 0xBB76FF;
    private static final double MAX_RENDER_DISTANCE_SQR = 192.0D * 192.0D;
    private static final double RADIUS = 26.0D;
    private static final double HALF_HEIGHT = 31.5D;
    private static final int SHELL_SEGMENTS = 72;
    private static final int HEIGHT_SEGMENTS = 8;
    private static final int CAP_RINGS = 7;

    private HubRaidShieldRenderer() {
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || !HubRaidClientData.isActive() || !ModDimensions.isRPGHubMirror(level)) {
            return;
        }

        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        Vec3 center = shieldVisualCenter();
        if (center.distanceToSqr(camera) > MAX_RENDER_DISTANCE_SQR) {
            return;
        }

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float age = level.getGameTime() + partialTick;
        float progress = Math.clamp(HubRaidClientData.progress(), 0.0F, 1.0F);
        float crackProgress = Math.clamp(HubRaidClientData.crackProgress(), 0.0F, 1.0F);

        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.debugFilledBox(), (pose, buffer) -> {
            PoseStack geometryStack = new PoseStack();
            renderShield(geometryStack, buffer, camera, center, age, progress, crackProgress);
        });
    }

    private static Vec3 shieldVisualCenter() {
        return new Vec3(HubIslandGenerator.CENTER_X + 0.5D, HubIslandGenerator.TOP_Y + 23.5D,
                HubIslandGenerator.CENTER_Z - 33.5D);
    }

    private static void renderShield(PoseStack poseStack, VertexConsumer buffer, Vec3 camera,
                                     Vec3 center, float age, float progress, float crackProgress) {
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        Matrix4f pose = poseStack.last().pose();

        float stress = 1.0F - progress;
        float visualCrack = Math.max(stress * 1.20F, (float) Math.sqrt(crackProgress) * 0.95F);
        double cameraAngle = Math.atan2(camera.z - center.z, camera.x - center.x);
        renderGlassShell(buffer, pose, age, stress);
        renderGlassCap(buffer, pose, age, stress);
        renderEdgeBands(buffer, pose, age, stress);
        renderVerticalSeams(buffer, pose, age, stress);
        renderLightSweep(buffer, pose, age);
        if (visualCrack > 0.004F) {
            renderStressCracks(buffer, pose, age, visualCrack, cameraAngle);
        }

        poseStack.popPose();
    }

    private static void renderGlassShell(VertexConsumer buffer, Matrix4f pose, float age, float stress) {
        float bottom = (float) -HALF_HEIGHT;
        float segmentHeight = (float) (HALF_HEIGHT * 2.0D / HEIGHT_SEGMENTS);
        for (int h = 0; h < HEIGHT_SEGMENTS; h++) {
            float y1 = bottom + segmentHeight * h;
            float y2 = y1 + segmentHeight;
            float vertical = (h + 0.5F) / HEIGHT_SEGMENTS;
            for (int i = 0; i < SHELL_SEGMENTS; i++) {
                double a1 = Math.PI * 2.0D * i / SHELL_SEGMENTS;
                double a2 = Math.PI * 2.0D * (i + 1) / SHELL_SEGMENTS;
                float shimmer = 0.5F + 0.5F * Mth.sin(age * 0.045F + i * 0.37F + h * 0.82F);
                int alpha = (int) (34.0F + stress * 18.0F + shimmer * 7.0F);
                int tint = blend(LIGHT_BLUE, ICE_WHITE, 0.22F + vertical * 0.18F);
                addCylinderQuad(buffer, pose, RADIUS, a1, a2, y1, y2, argb(alpha, tint));
            }
        }
    }

    private static void renderGlassCap(VertexConsumer buffer, Matrix4f pose, float age, float stress) {
        float y = (float) HALF_HEIGHT;
        for (int ring = 0; ring < CAP_RINGS; ring++) {
            double inner = RADIUS * ring / CAP_RINGS;
            double outer = RADIUS * (ring + 1) / CAP_RINGS;
            int segments = Math.max(16, (int) (SHELL_SEGMENTS * outer / RADIUS));
            for (int i = 0; i < segments; i++) {
                double a1 = Math.PI * 2.0D * i / segments;
                double a2 = Math.PI * 2.0D * (i + 1) / segments;
                float sheen = 0.5F + 0.5F * Mth.sin(age * 0.035F + ring * 0.9F + i * 0.23F);
                int alpha = (int) (20.0F + stress * 12.0F + sheen * 5.0F);
                addRadialQuad(buffer, pose, inner, outer, y, a1, a2, argb(alpha, blend(LIGHT_BLUE, ICE_WHITE, 0.42F)));
            }
        }
    }

    private static void renderEdgeBands(VertexConsumer buffer, Matrix4f pose, float age, float stress) {
        int color = argb((int) (126.0F + stress * 48.0F), blend(LIGHT_BLUE, ICE_WHITE, 0.62F));
        renderHorizontalBand(buffer, pose, (float) -HALF_HEIGHT, 0.28F, color);
        renderHorizontalBand(buffer, pose, (float) HALF_HEIGHT, 0.28F, color);
        renderHorizontalBand(buffer, pose, 0.0F, 0.16F, argb((int) (72.0F + stress * 42.0F), LIGHT_BLUE));

        float pulseY = (float) (-HALF_HEIGHT + (Mth.sin(age * 0.035F) * 0.5F + 0.5F) * HALF_HEIGHT * 2.0D);
        renderHorizontalBand(buffer, pose, pulseY, 0.10F, argb(82, blend(LIGHT_BLUE, ICE_WHITE, 0.75F)));
    }

    private static void renderVerticalSeams(VertexConsumer buffer, Matrix4f pose, float age, float stress) {
        int seams = 12;
        for (int i = 0; i < seams; i++) {
            double angle = Math.PI * 2.0D * i / seams;
            float width = i % 3 == 0 ? 0.020F : 0.013F;
            int alpha = (int) (86.0F + stress * 46.0F);
            addVerticalBand(buffer, pose, angle, width, (float) -HALF_HEIGHT, (float) HALF_HEIGHT,
                    argb(alpha, i % 3 == 0 ? ICE_WHITE : LIGHT_BLUE));
        }
    }

    private static void renderLightSweep(VertexConsumer buffer, Matrix4f pose, float age) {
        double startAngle = age * 0.018D;
        int strips = 18;
        for (int i = 0; i < strips; i++) {
            float t1 = i / (float) strips;
            float t2 = (i + 1) / (float) strips;
            float y1 = (float) (-HALF_HEIGHT + t1 * HALF_HEIGHT * 2.0D);
            float y2 = (float) (-HALF_HEIGHT + t2 * HALF_HEIGHT * 2.0D);
            double a1 = startAngle + t1 * Math.PI * 1.28D;
            double a2 = startAngle + t2 * Math.PI * 1.28D;
            addShellRibbon(buffer, pose, a1, a2, y1, y2, 0.030D, argb(112 - i * 3, ICE_WHITE));
        }
    }

    private static void renderStressCracks(VertexConsumer buffer, Matrix4f pose, float age, float stress, double cameraAngle) {
        int cracks = Math.clamp((int) (stress * 14.0F) + 4, 4, 12);
        for (int crack = 0; crack < cracks; crack++) {
            double spread = (crack - (cracks - 1) * 0.5D) * 0.17D;
            double angle = cameraAngle + spread + Math.sin(age * 0.014D + crack * 1.31D) * 0.038D;
            float y = (float) (HALF_HEIGHT * (0.36D - crack * 0.045D));
            int segments = 4 + crack % 4;
            for (int step = 0; step < segments; step++) {
                float y1 = y - step * 2.35F;
                float y2 = y1 - 2.15F - (step % 2) * 0.85F;
                double a1 = angle + Math.sin(age * 0.025D + crack * 1.4D + step) * 0.032D;
                double a2 = a1 + (step % 2 == 0 ? 0.044D : -0.038D);
                double glowWidth = 0.052D + stress * 0.026D;
                double coreWidth = 0.020D + stress * 0.010D;
                int glowAlpha = (int) (86.0F + stress * 108.0F);
                int coreAlpha = (int) (168.0F + stress * 72.0F);
                addShellRibbon(buffer, pose, a1, a2, y1, y2, 0.024D,
                        argb(glowAlpha, DAMAGE_VIOLET));
                addShellRibbon(buffer, pose, a1, a2, y1, y2, glowWidth,
                        argb(glowAlpha / 2, blend(DAMAGE_VIOLET, LIGHT_BLUE, 0.45F)));
                addShellRibbon(buffer, pose, a1, a2, y1, y2, coreWidth,
                        argb(coreAlpha, step % 2 == 0 ? ICE_WHITE : blend(ICE_WHITE, DAMAGE_VIOLET, 0.35F)));
            }
            if ((crack & 1) == 0) {
                double branchAngle = angle + 0.12D + Math.sin(age * 0.018D + crack) * 0.04D;
                float branchY = y - 3.2F - crack * 0.35F;
                addShellRibbon(buffer, pose, angle, branchAngle, branchY, branchY - 2.2F, 0.030D,
                        argb((int) (120.0F + stress * 70.0F), DAMAGE_VIOLET));
                addShellRibbon(buffer, pose, angle, branchAngle, branchY, branchY - 2.2F, 0.014D,
                        argb((int) (176.0F + stress * 56.0F), ICE_WHITE));
            }
        }
    }

    private static void renderHorizontalBand(VertexConsumer buffer, Matrix4f pose, float y, float halfHeight, int color) {
        for (int i = 0; i < SHELL_SEGMENTS; i++) {
            double a1 = Math.PI * 2.0D * i / SHELL_SEGMENTS;
            double a2 = Math.PI * 2.0D * (i + 0.78D) / SHELL_SEGMENTS;
            addCylinderQuad(buffer, pose, RADIUS + 0.10D, a1, a2, y - halfHeight, y + halfHeight, color);
        }
    }

    private static void addVerticalBand(VertexConsumer buffer, Matrix4f pose, double angle, double width,
                                        float y1, float y2, int color) {
        addCylinderQuad(buffer, pose, RADIUS + 0.12D, angle - width, angle + width, y1, y2, color);
    }

    private static void addShellRibbon(VertexConsumer buffer, Matrix4f pose, double a1, double a2,
                                       float y1, float y2, double width, int color) {
        Vec3 p1 = shellPoint(a1, y1);
        Vec3 p2 = shellPoint(a2, y2);
        Vec3 t1 = tangent(a1).scale(width);
        Vec3 t2 = tangent(a2).scale(width);
        addQuad(buffer, pose,
                p1.add(t1), p2.add(t2), p2.subtract(t2), p1.subtract(t1), color);
    }

    private static void addCylinderQuad(VertexConsumer buffer, Matrix4f pose, double radius, double a1, double a2,
                                        float y1, float y2, int color) {
        Vec3 p1 = point(radius, a1, y1);
        Vec3 p2 = point(radius, a2, y1);
        Vec3 p3 = point(radius, a2, y2);
        Vec3 p4 = point(radius, a1, y2);
        addQuad(buffer, pose, p1, p2, p3, p4, color);
    }

    private static void addRadialQuad(VertexConsumer buffer, Matrix4f pose, double inner, double outer,
                                      float y, double a1, double a2, int color) {
        addQuad(buffer, pose,
                point(inner, a1, y),
                point(outer, a1, y),
                point(outer, a2, y),
                point(inner, a2, y),
                color);
    }

    private static Vec3 shellPoint(double angle, float y) {
        return point(RADIUS + 0.18D, angle, y);
    }

    private static Vec3 point(double radius, double angle, float y) {
        return new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    private static Vec3 tangent(double angle) {
        return new Vec3(-Math.sin(angle), 0.0D, Math.cos(angle));
    }

    private static void addQuad(VertexConsumer buffer, Matrix4f pose, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, int color) {
        buffer.addVertex(pose, (float) p1.x, (float) p1.y, (float) p1.z).setColor(color);
        buffer.addVertex(pose, (float) p2.x, (float) p2.y, (float) p2.z).setColor(color);
        buffer.addVertex(pose, (float) p3.x, (float) p3.y, (float) p3.z).setColor(color);
        buffer.addVertex(pose, (float) p4.x, (float) p4.y, (float) p4.z).setColor(color);
    }

    private static int blend(int from, int to, float amount) {
        float t = Math.clamp(amount, 0.0F, 1.0F);
        int fr = from >> 16 & 0xFF;
        int fg = from >> 8 & 0xFF;
        int fb = from & 0xFF;
        int tr = to >> 16 & 0xFF;
        int tg = to >> 8 & 0xFF;
        int tb = to & 0xFF;
        int r = (int) (fr + (tr - fr) * t);
        int g = (int) (fg + (tg - fg) * t);
        int b = (int) (fb + (tb - fb) * t);
        return r << 16 | g << 8 | b;
    }

    private static int argb(int alpha, int rgb) {
        return Math.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }
}
