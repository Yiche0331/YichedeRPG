package com.yichede.yichederrpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.quest.QuestNpcMarkerManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.minecraft.util.TriState;

import java.util.IdentityHashMap;
import java.util.Map;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class QuestNpcMarkerRenderer {
    private static final double MAX_RENDER_DISTANCE_SQR = 128.0D * 128.0D;
    private static final float MARKER_SCALE = 0.075F;
    private static final int MARKER_COLOR = 0xFFFFE66A;
    private static final Map<EntityRenderState, Component> CUSTOM_MARKERS = new IdentityHashMap<>();

    private QuestNpcMarkerRenderer() {
    }

    @SubscribeEvent
    public static void onCanRenderNameTag(RenderNameTagEvent.CanRender event) {
        CUSTOM_MARKERS.remove(event.getEntityRenderState());
        if (!(event.getEntity() instanceof ArmorStand marker)) {
            return;
        }

        String text = event.getContent().getString();
        if (!"!".equals(text) && !"?".equals(text)) {
            return;
        }
        if (!isQuestMarker(marker)) {
            return;
        }

        if (!shouldRender(marker)) {
            event.setCanRender(TriState.FALSE);
            return;
        }

        CUSTOM_MARKERS.put(event.getEntityRenderState(), event.getContent());
        event.setCanRender(TriState.TRUE);
    }

    @SubscribeEvent
    public static void onDoRenderNameTag(RenderNameTagEvent.DoRender event) {
        Component content = CUSTOM_MARKERS.remove(event.getEntityRenderState());
        if (content == null) {
            return;
        }
        event.setCanceled(true);
        renderLargeMarker(event, content);
    }

    private static boolean isQuestMarker(ArmorStand marker) {
        return QuestNpcMarkerManager.isQuestMarker(marker);
    }

    private static boolean shouldRender(ArmorStand marker) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.getCameraEntity() == null
                || minecraft.getCameraEntity().distanceToSqr(marker) <= MAX_RENDER_DISTANCE_SQR;
    }

    private static void renderLargeMarker(RenderNameTagEvent.DoRender event, Component content) {
        Vec3 attachment = event.getEntityRenderState().nameTagAttachment;
        if (attachment == null) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Font font = event.getEntityRenderer().getFont();

        poseStack.pushPose();
        poseStack.translate(attachment.x, attachment.y + 0.5D, attachment.z);
        poseStack.rotate(event.getCameraRenderState().orientation);
        poseStack.scale(MARKER_SCALE, -MARKER_SCALE, MARKER_SCALE);

        float x = -font.width(content) / 2.0F;
        event.getSubmitNodeCollector().submitText(poseStack, x, 0.0F, content.getVisualOrderText(), false,
                Font.DisplayMode.NORMAL, event.getEntityRenderState().lightCoords, markerColor(content), 0, 0);
        poseStack.popPose();
    }

    private static int markerColor(Component content) {
        TextColor textColor = content.getStyle().getColor();
        return textColor == null ? MARKER_COLOR : 0xFF000000 | textColor.getValue();
    }
}
