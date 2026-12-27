package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.firearm.entity.FirearmBulletEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class FirearmBulletRenderer extends EntityRenderer<FirearmBulletEntity, FirearmBulletRenderer.State> {
    private static final float RAD_TO_DEG = 180.0F / (float) Math.PI;

    public FirearmBulletRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FirearmBulletEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.yRot = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        state.xRot = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());
        state.motion = entity.getDeltaMovement();
        state.explosive = entity.explosionRadius() > 0.0F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        alignToMotion(state, poseStack);

        float scale = state.explosive ? 1.45F : 1.0F;
        poseStack.scale(scale, scale, scale);

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) -> drawBullet(buffer, pose.pose(), state.lightCoords, state.explosive));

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

    private static void drawBullet(VertexConsumer buffer, Matrix4f pose, int light, boolean explosive) {
        float tail = explosive ? -0.34F : -0.42F;
        float bodyEnd = explosive ? 0.26F : 0.22F;
        float nose = explosive ? 0.44F : 0.38F;
        float halfWidth = explosive ? 0.095F : 0.055F;
        float halfHeight = explosive ? 0.095F : 0.055F;

        int bodyTop = explosive ? 0xFF55EFFF : 0xFFE8F7FF;
        int bodySide = explosive ? 0xFF2BAFC5 : 0xFF78EAF8;
        int bodyShadow = explosive ? 0xFF176978 : 0xFF2E93A5;
        int noseColor = explosive ? 0xFFFFB34F : 0xFFFFD76A;
        int noseLight = explosive ? 0xFFFFE0A0 : 0xFFFFF4BE;

        addBox(buffer, pose, tail, bodyEnd, halfWidth, halfHeight, bodyTop, bodySide, bodyShadow, light);
        addBox(buffer, pose, bodyEnd, nose, halfWidth * 0.72F, halfHeight * 0.72F,
                noseLight, noseColor, explosive ? 0xFFB85E25 : 0xFFB89032, light);

        float ringX = explosive ? -0.14F : -0.18F;
        addRing(buffer, pose, ringX, halfWidth + 0.012F, halfHeight + 0.012F,
                explosive ? 0xFFFF773D : 0xFFFFF0A8, light);
        addRing(buffer, pose, tail + 0.07F, halfWidth + 0.008F, halfHeight + 0.008F,
                explosive ? 0xFF8BDAE9 : 0xFF45C9DD, light);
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

    private static void addRing(VertexConsumer buffer, Matrix4f pose, float x, float halfWidth,
                                float halfHeight, int color, int light) {
        float thickness = 0.018F;
        addBox(buffer, pose, x - thickness, x + thickness, halfWidth, halfHeight, color, color, color, light);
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
        private boolean explosive;
    }
}
