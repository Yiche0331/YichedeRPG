package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yichede.yichederrpg.entity.BindingTrapEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;

public class BindingTrapRenderer extends EntityRenderer<BindingTrapEntity, EntityRenderState> {
    public BindingTrapRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        poseStack.pushPose();
        int light = 0x00F000F0;
        float pulse = 0.90F + (float) Math.sin(state.ageInTicks * 0.18F) * 0.10F;

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) -> {
            Matrix4f matrix = pose.pose();
            drawBase(buffer, matrix, light);
            drawRuneRing(buffer, matrix, light, pulse);
            drawBindingLines(buffer, matrix, light, pulse);
            drawAnchors(buffer, matrix, light);
            drawCore(buffer, matrix, light, pulse);
        });

        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private static void drawBase(VertexConsumer buffer, Matrix4f pose, int light) {
        addFlatDiamond(buffer, pose, 0.34F, 0.026F, 0xFF10232D, light);
        addDiamondFrame(buffer, pose, 0.60F, 0.054F, 0.012F, 0xFFFFE3A0, light);
        addDiamondFrame(buffer, pose, 0.50F, 0.066F, 0.007F, 0xFFBDF8FF, light);
        addBox(buffer, pose, -0.16F, 0.16F, 0.030F, 0.062F, -0.16F, 0.16F,
                0xFF1C3D49, 0xFF22525F, 0xFF081317, light);
    }

    private static void drawAnchors(VertexConsumer buffer, Matrix4f pose, int light) {
        for (int i = 0; i < 4; i++) {
            float angle = (float) (Math.PI * 0.5D * i + Math.PI * 0.25D);
            float x = (float) Math.cos(angle) * 0.57F;
            float z = (float) Math.sin(angle) * 0.57F;
            addFlatDiamondAt(buffer, pose, x, z, 0.090F, 0.082F, 0xFFFFE3A0, light);
            addFlatDiamondAt(buffer, pose, x, z, 0.052F, 0.096F, 0xFFE9FFFF, light);
            addBox(buffer, pose, x - 0.030F, x + 0.030F, 0.096F, 0.132F, z - 0.030F, z + 0.030F,
                    0xFFE9FFFF, 0xFF62D9F0, 0xFF16414D, light);
            addFlatBand(buffer, pose, x * 0.88F, z * 0.88F, x * 0.70F, z * 0.70F,
                    0.090F, 0.007F, 0xFFFFF1BE, light);
        }
    }

    private static void drawCore(VertexConsumer buffer, Matrix4f pose, int light, float pulse) {
        float r = 0.070F + pulse * 0.014F;
        addBox(buffer, pose, -r, r, 0.090F, 0.230F, -r, r,
                0xFFEFFFFF, 0xFF72E5FF, 0xFF173D4B, light);
        addBox(buffer, pose, -0.038F, 0.038F, 0.230F, 0.330F, -0.038F, 0.038F,
                0xFFFFFFFF, 0xFFA7F7FF, 0xFF276577, light);
    }

    private static void drawRuneRing(VertexConsumer buffer, Matrix4f pose, int light, float pulse) {
        float outerRadius = 0.49F + (pulse - 0.9F) * 0.035F;
        float innerRadius = 0.31F - (pulse - 0.9F) * 0.020F;
        float y = 0.084F + (pulse - 0.9F) * 0.012F;
        for (int i = 0; i < 16; i++) {
            float a1 = (float) (Math.PI * 2.0D * i / 16.0D);
            float a2 = (float) (Math.PI * 2.0D * (i + 0.45D) / 16.0D);
            addRingSegment(buffer, pose, outerRadius, y, a1, a2, 0xFFB9F8FF, light);
        }
        for (int i = 0; i < 8; i++) {
            float a1 = (float) (Math.PI * 2.0D * (i + 0.18D) / 8.0D);
            float a2 = (float) (Math.PI * 2.0D * (i + 0.45D) / 8.0D);
            addRingSegment(buffer, pose, innerRadius, y + 0.006F, a1, a2, 0xFFFFE9A8, light);
        }

        for (int i = 0; i < 8; i++) {
            float angle = (float) (Math.PI * 2.0D * i / 8.0D);
            float x = (float) Math.cos(angle) * outerRadius;
            float z = (float) Math.sin(angle) * outerRadius;
            addBox(buffer, pose, x - 0.022F, x + 0.022F, y - 0.014F, y + 0.018F, z - 0.022F, z + 0.022F,
                    0xFFFFFFFF, 0xFF83EEFF, 0xFF1B5262, light);
        }
    }

    private static void drawBindingLines(VertexConsumer buffer, Matrix4f pose, int light, float pulse) {
        float y = 0.118F + (pulse - 0.9F) * 0.014F;
        for (int i = 0; i < 8; i++) {
            float angle = (float) (Math.PI * 2.0D * i / 8.0D);
            float inner = i % 2 == 0 ? 0.15F : 0.19F;
            float outer = i % 2 == 0 ? 0.48F : 0.43F;
            float width = i % 2 == 0 ? 0.011F : 0.007F;
            int color = i % 2 == 0 ? 0xFFE7FFFF : 0xFFFFE39B;
            addFlatBand(buffer, pose,
                    (float) Math.cos(angle) * inner,
                    (float) Math.sin(angle) * inner,
                    (float) Math.cos(angle) * outer,
                    (float) Math.sin(angle) * outer,
                    y, width, color, light);
        }
    }

    private static void addRingSegment(VertexConsumer buffer, Matrix4f pose, float radius, float y,
                                       float a1, float a2, int color, int light) {
        float thickness = 0.018F;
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
                color, light);
    }

    private static void addFlatDiamond(VertexConsumer buffer, Matrix4f pose, float radius, float y, int color, int light) {
        addQuad(buffer, pose,
                0.0F, y, -radius,
                radius, y, 0.0F,
                0.0F, y, radius,
                -radius, y, 0.0F,
                color, light);
    }

    private static void addFlatDiamondAt(VertexConsumer buffer, Matrix4f pose, float centerX, float centerZ,
                                         float radius, float y, int color, int light) {
        addQuad(buffer, pose,
                centerX, y, centerZ - radius,
                centerX + radius, y, centerZ,
                centerX, y, centerZ + radius,
                centerX - radius, y, centerZ,
                color, light);
    }

    private static void addDiamondFrame(VertexConsumer buffer, Matrix4f pose, float radius, float y,
                                        float halfWidth, int color, int light) {
        addFlatBand(buffer, pose, 0.0F, -radius, radius, 0.0F, y, halfWidth, color, light);
        addFlatBand(buffer, pose, radius, 0.0F, 0.0F, radius, y, halfWidth, color, light);
        addFlatBand(buffer, pose, 0.0F, radius, -radius, 0.0F, y, halfWidth, color, light);
        addFlatBand(buffer, pose, -radius, 0.0F, 0.0F, -radius, y, halfWidth, color, light);
    }

    private static void addFlatBand(VertexConsumer buffer, Matrix4f pose,
                                    float x1, float z1, float x2, float z2, float y,
                                    float halfWidth, int color, int light) {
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
                color, light);
    }

    private static void addBox(VertexConsumer buffer, Matrix4f pose,
                               float minX, float maxX, float minY, float maxY, float minZ, float maxZ,
                               int top, int side, int shadow, int light) {
        addQuad(buffer, pose, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ, top, light);
        addQuad(buffer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, minY, minZ, minX, minY, minZ, shadow, light);
        addQuad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ, side, light);
        addQuad(buffer, pose, maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, side, light);
        addQuad(buffer, pose, maxX, minY, maxZ, minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ, side, light);
        addQuad(buffer, pose, minX, minY, maxZ, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, side, light);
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

}
