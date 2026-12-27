package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.entity.BandageProjectileEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class BandageProjectileRenderer extends EntityRenderer<BandageProjectileEntity, BandageProjectileRenderer.State> {
    private static final float TAIL_X = -0.9F;
    private static final float FRONT_X = 0.42F;
    private static final float HALF_WIDTH = 0.085F;
    private static final float HALF_THICKNESS = 0.028F;

    public BandageProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BandageProjectileEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, state.yRot - 90.0F);
        poseStack.rotateDegrees(Axis.ZP, state.xRot);
        poseStack.rotateDegrees(Axis.XP, state.ageInTicks * 22.0F);

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) -> {
            Matrix4f matrix = pose.pose();
            drawBandageBody(buffer, matrix, state.lightCoords);
            drawWrapMarks(buffer, matrix, state.lightCoords);
        });

        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private static void drawBandageBody(VertexConsumer buffer, Matrix4f pose, int light) {
        int top = 0xFFF6F0DF;
        int side = 0xFFE1D6BD;
        int shadow = 0xFFC6B994;

        addQuad(buffer, pose, TAIL_X, -HALF_WIDTH, -HALF_THICKNESS, FRONT_X, -HALF_WIDTH, -HALF_THICKNESS,
                FRONT_X, HALF_WIDTH, -HALF_THICKNESS, TAIL_X, HALF_WIDTH, -HALF_THICKNESS, top, light);
        addQuad(buffer, pose, TAIL_X, HALF_WIDTH, HALF_THICKNESS, FRONT_X, HALF_WIDTH, HALF_THICKNESS,
                FRONT_X, -HALF_WIDTH, HALF_THICKNESS, TAIL_X, -HALF_WIDTH, HALF_THICKNESS, shadow, light);
        addQuad(buffer, pose, TAIL_X, HALF_WIDTH, -HALF_THICKNESS, FRONT_X, HALF_WIDTH, -HALF_THICKNESS,
                FRONT_X, HALF_WIDTH, HALF_THICKNESS, TAIL_X, HALF_WIDTH, HALF_THICKNESS, side, light);
        addQuad(buffer, pose, TAIL_X, -HALF_WIDTH, HALF_THICKNESS, FRONT_X, -HALF_WIDTH, HALF_THICKNESS,
                FRONT_X, -HALF_WIDTH, -HALF_THICKNESS, TAIL_X, -HALF_WIDTH, -HALF_THICKNESS, side, light);
        addQuad(buffer, pose, FRONT_X, -HALF_WIDTH, -HALF_THICKNESS, FRONT_X, -HALF_WIDTH, HALF_THICKNESS,
                FRONT_X, HALF_WIDTH, HALF_THICKNESS, FRONT_X, HALF_WIDTH, -HALF_THICKNESS, top, light);
        addQuad(buffer, pose, TAIL_X, HALF_WIDTH, -HALF_THICKNESS, TAIL_X, HALF_WIDTH, HALF_THICKNESS,
                TAIL_X, -HALF_WIDTH, HALF_THICKNESS, TAIL_X, -HALF_WIDTH, -HALF_THICKNESS, shadow, light);
    }

    private static void drawWrapMarks(VertexConsumer buffer, Matrix4f pose, int light) {
        int mark = 0xFFB9AA83;
        addRingMark(buffer, pose, -0.48F, mark, light);
        addRingMark(buffer, pose, -0.05F, mark, light);
    }

    private static void addRingMark(VertexConsumer buffer, Matrix4f pose, float x, int color, int light) {
        float minX = x - 0.028F;
        float maxX = x + 0.028F;
        float pad = 0.006F;
        addQuad(buffer, pose, minX, -HALF_WIDTH - pad, -HALF_THICKNESS - pad, maxX, -HALF_WIDTH - pad, -HALF_THICKNESS - pad,
                maxX, HALF_WIDTH + pad, -HALF_THICKNESS - pad, minX, HALF_WIDTH + pad, -HALF_THICKNESS - pad, color, light);
        addQuad(buffer, pose, minX, HALF_WIDTH + pad, HALF_THICKNESS + pad, maxX, HALF_WIDTH + pad, HALF_THICKNESS + pad,
                maxX, -HALF_WIDTH - pad, HALF_THICKNESS + pad, minX, -HALF_WIDTH - pad, HALF_THICKNESS + pad, color, light);
    }

    private static void addQuad(VertexConsumer buffer, Matrix4f pose,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            int color, int light) {
        buffer.addVertex(pose, x1, y1, z1).setColor(color).setLight(light);
        buffer.addVertex(pose, x2, y2, z2).setColor(color).setLight(light);
        buffer.addVertex(pose, x3, y3, z3).setColor(color).setLight(light);
        buffer.addVertex(pose, x4, y4, z4).setColor(color).setLight(light);
    }

    public static class State extends EntityRenderState {
        private float yRot;
        private float xRot;
    }
}
