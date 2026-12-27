package com.yichede.yichederrpg.chaos.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.packet.SyncChaosDaoFruitMarkerPacket;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class ChaosDaoFruitBeamRenderer {
    private static final double MAX_RENDER_DISTANCE_SQR = 160.0D * 160.0D;
    private static final int BEAM_HEIGHT = 36;
    private static final int OUTER_COLOR = 0x7B3FF2;
    private static final int CORE_COLOR = 0x55DDE0;
    private static final Map<UUID, Marker> MARKERS = new LinkedHashMap<>();

    private ChaosDaoFruitBeamRenderer() {
    }

    public static void updateMarker(SyncChaosDaoFruitMarkerPacket packet) {
        if (packet.active()) {
            MARKERS.put(packet.entityId(), new Marker(
                    packet.entityId(), packet.entityNetworkId(), packet.dimensionId(), packet.pos()));
        } else {
            MARKERS.remove(packet.entityId());
        }
    }

    public static void clear() {
        MARKERS.clear();
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        if (MARKERS.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        String currentDimension = minecraft.level.dimension().identifier().toString();
        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long gameTime = minecraft.level.getGameTime();
        float outerTime = Math.floorMod(gameTime, 40L) + partialTick;
        float coreTime = Math.floorMod(gameTime + 20L, 40L) + partialTick;

        for (Marker marker : MARKERS.values()) {
            if (!currentDimension.equals(marker.dimensionId())) {
                continue;
            }

            Vec3 origin = markerOrigin(minecraft, marker, partialTick);
            double x = origin.x - camera.x;
            double y = origin.y - camera.y;
            double z = origin.z - camera.z;
            if (x * x + y * y + z * z > MAX_RENDER_DISTANCE_SQR) {
                continue;
            }

            poseStack.pushPose();
            poseStack.translate(x, y, z);
            submitBeam(event, poseStack, outerTime, OUTER_COLOR, 0.08F, 0.16F);
            submitBeam(event, poseStack, coreTime, CORE_COLOR, 0.025F, 0.055F);
            poseStack.popPose();
        }
    }

    private static Vec3 markerOrigin(Minecraft minecraft, Marker marker, float partialTick) {
        Entity entity = minecraft.level.getEntity(marker.entityNetworkId());
        if (entity instanceof ItemEntity item
                && item.getUUID().equals(marker.entityId())
                && item.getItem().is(ModItems.CHAOS_DAO_FRUIT.get())) {
            Vec3 itemPos = item.getPosition(partialTick);
            return new Vec3(itemPos.x - 0.5D, itemPos.y + 1.15D, itemPos.z - 0.5D);
        }
        BlockPos pos = marker.pos();
        return new Vec3(pos.getX(), pos.getY() + 1.15D, pos.getZ());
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

    private record Marker(UUID entityId, int entityNetworkId, String dimensionId, BlockPos pos) {
    }
}
