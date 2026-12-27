package com.yichede.yichederrpg.nest.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.packet.SyncNestRiftMarkersPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.LinkedHashMap;
import java.util.Map;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class NestRiftBeamRenderer {
    private static final double MAX_RENDER_DISTANCE_SQR = 768.0D * 768.0D;
    private static final int BEAM_HEIGHT = 128;
    private static final Map<String, Marker> MARKERS = new LinkedHashMap<>();
    private static String markerDimension = "";

    private NestRiftBeamRenderer() {
    }

    public static void updateMarkers(SyncNestRiftMarkersPacket packet) {
        markerDimension = packet.dimensionId();
        MARKERS.clear();
        for (SyncNestRiftMarkersPacket.Marker marker : packet.markers()) {
            MARKERS.put(marker.id(), new Marker(marker.pos(), marker.color()));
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
        float outerTime = Math.floorMod(gameTime, 40L) + partialTick;
        float coreTime = Math.floorMod(gameTime + 20L, 40L) + partialTick;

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
            submitBeam(event, poseStack, outerTime, marker.color(), 0.10F, 0.18F);
            submitBeam(event, poseStack, coreTime, brighten(marker.color()), 0.025F, 0.06F);
            poseStack.popPose();
        }
    }

    private static void submitBeam(SubmitCustomGeometryEvent event, PoseStack poseStack, float animationTime,
            int color, float innerRadius, float outerRadius) {
        BeaconRenderer.submitBeaconBeam(
                poseStack,
                event.getSubmitNodeCollector(),
                BeaconRenderer.BEAM_LOCATION,
                1.0F,
                animationTime,
                0,
                BEAM_HEIGHT,
                color,
                innerRadius,
                outerRadius
        );
    }

    private static int brighten(int color) {
        int red = ((color >> 16) & 0xFF) + 0x1FE;
        int green = ((color >> 8) & 0xFF) + 0x1FE;
        int blue = (color & 0xFF) + 0x1FE;
        return (red / 3 << 16) | (green / 3 << 8) | blue / 3;
    }

    private record Marker(BlockPos pos, int color) {
    }
}
