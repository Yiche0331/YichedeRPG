package com.yichede.yichederrpg.dungeon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonEventMarkersPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class DungeonEventBeamRenderer {
    private static final double MAX_RENDER_DISTANCE_SQR = 1024.0D * 1024.0D;
    private static final int BEAM_HEIGHT = 320;
    private static final int GUIDE_BEAM_HEIGHT = 42;
    private static final Map<String, Marker> MARKERS = new LinkedHashMap<>();
    private static String markerDimension = "";

    private DungeonEventBeamRenderer() {
    }

    public static void updateMarkers(SyncDungeonEventMarkersPacket packet) {
        markerDimension = packet.dimensionId();
        MARKERS.clear();
        for (SyncDungeonEventMarkersPacket.Marker marker : packet.markers()) {
            MARKERS.put(marker.id(), new Marker(marker.pos(), marker.color(), marker.style()));
        }
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        if (MARKERS.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        String currentDimension = mc.level.dimension().identifier().toString();
        if (!currentDimension.equals(markerDimension)) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long gameTime = mc.level.getGameTime();
        float animationTime = Math.floorMod(gameTime, 40L) + partialTick;
        float alternateAnimationTime = Math.floorMod(gameTime + 37L, 40L) + partialTick;
        float age = gameTime + partialTick;

        for (Marker marker : MARKERS.values()) {
            BlockPos pos = marker.pos();
            double x = pos.getX() - camera.x;
            double y = pos.getY() - camera.y;
            double z = pos.getZ() - camera.z;
            if (x * x + y * y + z * z > MAX_RENDER_DISTANCE_SQR) {
                continue;
            }

            poseStack.pushPose();
            poseStack.translate(x, y, z);
            BeaconRenderer.submitBeaconBeam(
                    poseStack,
                    event.getSubmitNodeCollector(),
                    BeaconRenderer.BEAM_LOCATION,
                    1.0F,
                    animationTime,
                    0,
                    BEAM_HEIGHT,
                    marker.color(),
                    marker.style() == 1 ? 0.30F : marker.style() == 2 ? 0.18F : 0.24F,
                    marker.style() == 1 ? 0.50F : marker.style() == 2 ? 0.32F : 0.40F
            );
            BeaconRenderer.submitBeaconBeam(
                    poseStack,
                    event.getSubmitNodeCollector(),
                    BeaconRenderer.BEAM_LOCATION,
                    1.0F,
                    alternateAnimationTime,
                    0,
                    BEAM_HEIGHT,
                    brighten(marker.color(), 0.45F),
                    0.055F,
                    0.15F
            );

            event.getSubmitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                    drawRunicMarker(buffer, pose.pose(), marker, age));
            poseStack.popPose();

            int guideCount = marker.style() == 2 ? 0 : marker.style() == 1 ? 6 : 4;
            double guideRadius = marker.style() == 1 ? 4.8D : 3.25D;
            for (int i = 0; i < guideCount; i++) {
                double angle = age * 0.018D + Math.PI * 2.0D * i / guideCount;
                renderGuideBeam(event, poseStack, animationTime,
                        x + Math.cos(angle) * guideRadius,
                        y + 0.08D,
                        z + Math.sin(angle) * guideRadius,
                        marker.color());
            }
        }
    }

    private static void drawRunicMarker(VertexConsumer buffer, Matrix4f pose, Marker marker, float age) {
        float scale = marker.style() == 1 ? 1.35F : marker.style() == 2 ? 0.72F : 1.0F;
        float rotation = age * 0.022F;
        int primary = colorWithAlpha(marker.color(), 0xE8);
        int bright = colorWithAlpha(brighten(marker.color(), 0.62F), 0xF8);
        int soft = colorWithAlpha(brighten(marker.color(), 0.28F), 0xA8);

        drawBrokenRing(buffer, pose, 2.35F * scale, 0.055F, rotation, 20, primary);
        drawBrokenRing(buffer, pose, 3.15F * scale, 0.075F, -rotation * 0.72F, 28, soft);
        if (marker.style() == 1) {
            drawBrokenRing(buffer, pose, 4.15F * scale, 0.095F, rotation * 0.46F, 36, bright);
        }

        int runeCount = marker.style() == 1 ? 12 : marker.style() == 2 ? 6 : 8;
        float runeRadius = (marker.style() == 1 ? 3.72F : 2.82F) * scale;
        for (int i = 0; i < runeCount; i++) {
            float angle = rotation * 0.55F + (float) (Math.PI * 2.0D * i / runeCount);
            float x = (float) Math.cos(angle) * runeRadius;
            float z = (float) Math.sin(angle) * runeRadius;
            float pulse = 0.82F + (float) Math.sin(age * 0.12F + i) * 0.18F;
            addFlatDiamond(buffer, pose, x, z, 0.18F * scale * pulse, 0.105F, bright);
            addFlatBand(buffer, pose, x * 0.38F, z * 0.38F, x * 0.86F, z * 0.86F,
                    0.088F, 0.018F * scale, soft);
        }

        int crownCount = marker.style() == 1 ? 8 : marker.style() == 2 ? 4 : 6;
        float crownRadius = (marker.style() == 1 ? 2.05F : 1.55F) * scale;
        for (int i = 0; i < crownCount; i++) {
            float angle = -rotation * 1.6F + (float) (Math.PI * 2.0D * i / crownCount);
            float x = (float) Math.cos(angle) * crownRadius;
            float z = (float) Math.sin(angle) * crownRadius;
            float y = 2.15F + (float) Math.sin(age * 0.09F + i * 0.8F) * 0.28F;
            addOctahedron(buffer, pose, x, y, z, (marker.style() == 1 ? 0.22F : 0.16F) * scale, bright);
        }
    }

    private static void drawBrokenRing(VertexConsumer buffer, Matrix4f pose, float radius, float y,
            float rotation, int segments, int color) {
        for (int i = 0; i < segments; i++) {
            if (i % 4 == 3) {
                continue;
            }
            float a1 = rotation + (float) (Math.PI * 2.0D * (i + 0.08D) / segments);
            float a2 = rotation + (float) (Math.PI * 2.0D * (i + 0.80D) / segments);
            addRingSegment(buffer, pose, radius, y, a1, a2, 0.035F, color);
        }
    }

    private static void addRingSegment(VertexConsumer buffer, Matrix4f pose, float radius, float y,
            float a1, float a2, float thickness, int color) {
        float inner = radius - thickness;
        float outer = radius + thickness;
        float x1 = (float) Math.cos(a1);
        float z1 = (float) Math.sin(a1);
        float x2 = (float) Math.cos(a2);
        float z2 = (float) Math.sin(a2);
        addQuad(buffer, pose,
                x1 * inner, y, z1 * inner,
                x2 * inner, y, z2 * inner,
                x2 * outer, y, z2 * outer,
                x1 * outer, y, z1 * outer,
                color);
    }

    private static void addFlatBand(VertexConsumer buffer, Matrix4f pose,
            float x1, float z1, float x2, float z2, float y, float halfWidth, int color) {
        float dx = x2 - x1;
        float dz = z2 - z1;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        if (length <= 0.001F) {
            return;
        }
        float nx = -dz / length * halfWidth;
        float nz = dx / length * halfWidth;
        addQuad(buffer, pose,
                x1 + nx, y, z1 + nz,
                x2 + nx, y, z2 + nz,
                x2 - nx, y, z2 - nz,
                x1 - nx, y, z1 - nz,
                color);
    }

    private static void addFlatDiamond(VertexConsumer buffer, Matrix4f pose, float x, float z,
            float radius, float y, int color) {
        addQuad(buffer, pose,
                x, y, z - radius,
                x + radius, y, z,
                x, y, z + radius,
                x - radius, y, z,
                color);
    }

    private static void addOctahedron(VertexConsumer buffer, Matrix4f pose, float x, float y, float z,
            float radius, int color) {
        float top = y + radius * 1.45F;
        float bottom = y - radius * 1.45F;
        addTriAsQuad(buffer, pose, x, top, z, x + radius, y, z, x, y, z + radius, color);
        addTriAsQuad(buffer, pose, x, top, z, x, y, z + radius, x - radius, y, z, color);
        addTriAsQuad(buffer, pose, x, top, z, x - radius, y, z, x, y, z - radius, color);
        addTriAsQuad(buffer, pose, x, top, z, x, y, z - radius, x + radius, y, z, color);
        addTriAsQuad(buffer, pose, x, bottom, z, x, y, z + radius, x + radius, y, z, color);
        addTriAsQuad(buffer, pose, x, bottom, z, x - radius, y, z, x, y, z + radius, color);
        addTriAsQuad(buffer, pose, x, bottom, z, x, y, z - radius, x - radius, y, z, color);
        addTriAsQuad(buffer, pose, x, bottom, z, x + radius, y, z, x, y, z - radius, color);
    }

    private static void addTriAsQuad(VertexConsumer buffer, Matrix4f pose,
            float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
            int color) {
        buffer.addVertex(pose, x1, y1, z1).setColor(color);
        buffer.addVertex(pose, x2, y2, z2).setColor(color);
        buffer.addVertex(pose, x3, y3, z3).setColor(color);
        buffer.addVertex(pose, x3, y3, z3).setColor(color);
    }

    private static void addQuad(VertexConsumer buffer, Matrix4f pose,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4, int color) {
        buffer.addVertex(pose, x1, y1, z1).setColor(color);
        buffer.addVertex(pose, x2, y2, z2).setColor(color);
        buffer.addVertex(pose, x3, y3, z3).setColor(color);
        buffer.addVertex(pose, x4, y4, z4).setColor(color);
    }

    private static void renderGuideBeam(SubmitCustomGeometryEvent event, PoseStack poseStack, float animationTime,
            double x, double y, double z, int color) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        BeaconRenderer.submitBeaconBeam(
                poseStack,
                event.getSubmitNodeCollector(),
                BeaconRenderer.BEAM_LOCATION,
                1.0F,
                animationTime,
                0,
                GUIDE_BEAM_HEIGHT,
                brighten(color, 0.25F),
                0.06F,
                0.14F
        );
        poseStack.popPose();
    }

    private static int brighten(int color, float amount) {
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        red += (int) ((255 - red) * amount);
        green += (int) ((255 - green) * amount);
        blue += (int) ((255 - blue) * amount);
        return red << 16 | green << 8 | blue;
    }

    private static int colorWithAlpha(int color, int alpha) {
        return alpha << 24 | color & 0xFFFFFF;
    }

    private record Marker(BlockPos pos, int color, int style) {
    }
}
