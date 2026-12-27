package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.block.SpiritFluidPumpBlock;
import com.yichede.yichederrpg.blockentity.SpiritFluidPumpBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public class SpiritFluidPumpRenderer
        implements BlockEntityRenderer<SpiritFluidPumpBlockEntity, SpiritFluidPumpRenderer.State> {
    private static final int CYAN = 0xFF65F3F5;
    private static final int DEEP_CYAN = 0xFF247F8A;
    private static final int GOLD = 0xFFE1B84E;
    private static final int VIOLET = 0xFF7B4BC2;

    public SpiritFluidPumpRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SpiritFluidPumpBlockEntity pump, State state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(pump, state, partialTicks, cameraPosition, breakProgress);
        Level level = pump.getLevel();
        state.active = pump.getBlockState().getValue(SpiritFluidPumpBlock.ACTIVE);
        state.age = level == null ? 0.0F : level.getGameTime() + partialTicks;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.active) return;

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.025D, 0.5D);
        poseStack.rotateDegrees(Axis.YP, state.age * 9.0F);
        collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) ->
                drawRotor(buffer, pose.pose(), LightCoordsUtil.FULL_BRIGHT));
        poseStack.popPose();
    }

    private static void drawRotor(VertexConsumer buffer, Matrix4f pose, int light) {
        drawBox(buffer, pose, -0.09F, -0.025F, -0.09F, 0.09F, 0.055F, 0.09F, GOLD, light);
        drawBox(buffer, pose, 0.10F, -0.015F, -0.035F, 0.38F, 0.035F, 0.035F, CYAN, light);
        drawBox(buffer, pose, -0.38F, -0.015F, -0.035F, -0.10F, 0.035F, 0.035F, DEEP_CYAN, light);
        drawBox(buffer, pose, -0.035F, -0.015F, 0.10F, 0.035F, 0.035F, 0.38F, VIOLET, light);
        drawBox(buffer, pose, -0.035F, -0.015F, -0.38F, 0.035F, 0.035F, -0.10F, CYAN, light);
    }

    private static void drawBox(VertexConsumer buffer, Matrix4f pose,
            float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int color, int light) {
        addQuad(buffer, pose, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ, color, light);
        addQuad(buffer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, minY, minZ, minX, minY, minZ, color, light);
        addQuad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ, color, light);
        addQuad(buffer, pose, maxX, minY, maxZ, minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ, color, light);
        addQuad(buffer, pose, minX, minY, maxZ, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, color, light);
        addQuad(buffer, pose, maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, color, light);
    }

    private static void addQuad(VertexConsumer buffer, Matrix4f pose,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4, int color, int light) {
        buffer.addVertex(pose, x1, y1, z1).setColor(color).setLight(light);
        buffer.addVertex(pose, x2, y2, z2).setColor(color).setLight(light);
        buffer.addVertex(pose, x3, y3, z3).setColor(color).setLight(light);
        buffer.addVertex(pose, x4, y4, z4).setColor(color).setLight(light);
    }

    public static class State extends BlockEntityRenderState {
        private boolean active;
        private float age;
    }
}
