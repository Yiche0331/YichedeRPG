package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.entity.MagicFireballEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class MagicFireballRenderer extends EntityRenderer<MagicFireballEntity, MagicFireballRenderer.State> {
    private static final float RAD_TO_DEG = 180.0F / (float) Math.PI;

    public MagicFireballRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MagicFireballEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
        state.motion = entity.getDeltaMovement();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        alignToMotion(state, poseStack);
        poseStack.rotateDegrees(Axis.XP, state.ageInTicks * 18.0F);

        int light = 0x00F000F0;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) -> {
            Matrix4f matrix = pose.pose();
            drawFireCore(buffer, matrix, light);
            drawFireFins(buffer, matrix, light);
        });

        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private static void alignToMotion(State state, PoseStack poseStack) {
        Vec3 motion = state.motion;
        if (motion.lengthSqr() > 1.0E-5D) {
            double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            float yaw = (float) Mth.atan2(motion.x, motion.z) * RAD_TO_DEG;
            float pitch = (float) Mth.atan2(motion.y, horizontal) * RAD_TO_DEG;
            poseStack.rotateDegrees(Axis.YP, yaw - 90.0F);
            poseStack.rotateDegrees(Axis.ZP, pitch);
            return;
        }
        poseStack.rotateDegrees(Axis.YP, state.yRot - 90.0F);
        poseStack.rotateDegrees(Axis.ZP, state.xRot);
    }

    private static void drawFireCore(VertexConsumer buffer, Matrix4f pose, int light) {
        addBox(buffer, pose, -0.18F, 0.22F, 0.14F, 0.14F,
                0xFFFFF1A8, 0xFFFF8A2D, 0xFFB93415, light);
        addBox(buffer, pose, -0.32F, -0.16F, 0.20F, 0.20F,
                0xFFFFC86B, 0xFFFF5B16, 0xFF7A1E0A, light);
    }

    private static void drawFireFins(VertexConsumer buffer, Matrix4f pose, int light) {
        int outer = 0xFFFF4A12;
        int inner = 0xFFFFD15C;
        addDiamond(buffer, pose, -0.10F, 0.00F, -0.24F, 0.36F, 0.00F, 0.00F, inner, light);
        addDiamond(buffer, pose, -0.10F, -0.24F, 0.00F, 0.36F, 0.00F, 0.00F, outer, light);
        addDiamond(buffer, pose, -0.36F, 0.00F, -0.18F, 0.12F, 0.00F, 0.00F, outer, light);
        addDiamond(buffer, pose, -0.36F, -0.18F, 0.00F, 0.12F, 0.00F, 0.00F, inner, light);
    }

    private static void addBox(VertexConsumer buffer, Matrix4f pose, float minX, float maxX,
                               float halfWidth, float halfHeight, int top, int side, int shadow, int light) {
        addQuad(buffer, pose, minX, -halfWidth, -halfHeight, maxX, -halfWidth, -halfHeight,
                maxX, halfWidth, -halfHeight, minX, halfWidth, -halfHeight, top, light);
        addQuad(buffer, pose, minX, halfWidth, halfHeight, maxX, halfWidth, halfHeight,
                maxX, -halfWidth, halfHeight, minX, -halfWidth, halfHeight, shadow, light);
        addQuad(buffer, pose, minX, halfWidth, -halfHeight, maxX, halfWidth, -halfHeight,
                maxX, halfWidth, halfHeight, minX, halfWidth, halfHeight, side, light);
        addQuad(buffer, pose, minX, -halfWidth, halfHeight, maxX, -halfWidth, halfHeight,
                maxX, -halfWidth, -halfHeight, minX, -halfWidth, -halfHeight, side, light);
        addQuad(buffer, pose, maxX, -halfWidth, -halfHeight, maxX, -halfWidth, halfHeight,
                maxX, halfWidth, halfHeight, maxX, halfWidth, -halfHeight, top, light);
        addQuad(buffer, pose, minX, halfWidth, -halfHeight, minX, halfWidth, halfHeight,
                minX, -halfWidth, halfHeight, minX, -halfWidth, -halfHeight, shadow, light);
    }

    private static void addDiamond(VertexConsumer buffer, Matrix4f pose, float centerX, float y1, float z1,
                                   float centerY, float y2, float z2, int color, int light) {
        addQuad(buffer, pose,
                centerX, y1, z1,
                centerX + 0.18F, centerY, z2,
                centerX, y2, -z1,
                centerX - 0.18F, -centerY, -z2,
                color, light);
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
        private Vec3 motion = Vec3.ZERO;
    }
}
