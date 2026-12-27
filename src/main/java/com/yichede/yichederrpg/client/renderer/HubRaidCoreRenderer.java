package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.blockentity.HubRaidCoreBlockEntity;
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

public class HubRaidCoreRenderer implements BlockEntityRenderer<HubRaidCoreBlockEntity, HubRaidCoreRenderer.State> {
    private static final int PALE_CYAN = 0xFFD9FBFF;
    private static final int BRIGHT_CYAN = 0xFF6DE8F2;
    private static final int DEEP_CYAN = 0xFF247A8A;
    private static final int PALE_VIOLET = 0xFFD9C8FF;
    private static final int VIOLET = 0xFF8059CC;
    private static final int DEEP_VIOLET = 0xFF30204F;
    private static final int GOLD = 0xFFE2B857;
    private static final int DARK_GOLD = 0xFF81622A;

    public HubRaidCoreRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(HubRaidCoreBlockEntity core, State state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(core, state, partialTicks, cameraPosition, breakProgress);
        Level level = core.getLevel();
        state.visible = level != null;
        state.age = level == null ? 0.0F : level.getGameTime() + partialTicks;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (!state.visible) {
            return;
        }

        float age = state.age;
        float bob = (float) Math.sin(age * 0.085F) * 0.065F;
        float pulse = 1.0F + (float) Math.sin(age * 0.13F) * 0.025F;

        submitCrystal(poseStack, submitNodeCollector, age, bob, pulse);
        submitOuterHalo(poseStack, submitNodeCollector, age, bob);
        submitInnerHalo(poseStack, submitNodeCollector, age, bob);
        submitRuneBase(poseStack, submitNodeCollector, age, bob);
    }

    private static void submitCrystal(PoseStack poseStack, SubmitNodeCollector collector,
                                      float age, float bob, float pulse) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 1.15D + bob, 0.5D);
        poseStack.rotateDegrees(Axis.YP, age * 0.95F);
        poseStack.rotateDegrees(Axis.ZP, (float) Math.sin(age * 0.055F) * 4.0F);
        poseStack.scale(pulse, pulse, pulse);
        collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) ->
                drawFacetedCrystal(buffer, pose.pose(), LightCoordsUtil.FULL_BRIGHT));
        poseStack.popPose();
    }

    private static void submitOuterHalo(PoseStack poseStack, SubmitNodeCollector collector,
                                        float age, float bob) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 1.15D + bob, 0.5D);
        poseStack.rotateDegrees(Axis.YP, -age * 1.35F);
        poseStack.rotateDegrees(Axis.XP, 64.0F);
        collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) -> {
            Matrix4f matrix = pose.pose();
            int light = LightCoordsUtil.FULL_BRIGHT;
            drawSegmentedRing(buffer, matrix, 0.52F, 0.032F, 0.026F, 16, 0.62F,
                    PALE_CYAN, DEEP_CYAN, light);
            drawOrbitShards(buffer, matrix, age, 0.615F, 6, BRIGHT_CYAN, VIOLET, light);
        });
        poseStack.popPose();
    }

    private static void submitInnerHalo(PoseStack poseStack, SubmitNodeCollector collector,
                                        float age, float bob) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 1.15D + bob, 0.5D);
        poseStack.rotateDegrees(Axis.YP, age * 1.7F);
        poseStack.rotateDegrees(Axis.ZP, 58.0F);
        collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) ->
                drawSegmentedRing(buffer, pose.pose(), 0.405F, 0.024F, 0.021F, 12, 0.58F,
                        GOLD, DARK_GOLD, LightCoordsUtil.FULL_BRIGHT));
        poseStack.popPose();
    }

    private static void submitRuneBase(PoseStack poseStack, SubmitNodeCollector collector,
                                       float age, float bob) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.49D + bob * 0.28F, 0.5D);
        poseStack.rotateDegrees(Axis.YP, age * 0.42F);
        collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) ->
                drawRuneBase(buffer, pose.pose(), LightCoordsUtil.FULL_BRIGHT));
        poseStack.popPose();
    }

    private static void drawFacetedCrystal(VertexConsumer buffer, Matrix4f pose, int light) {
        int segments = 8;
        float upperRadius = 0.205F;
        float waistRadius = 0.305F;
        float lowerRadius = 0.19F;
        float upperY = 0.29F;
        float waistY = -0.015F;
        float lowerY = -0.31F;
        float topY = 0.63F;
        float bottomY = -0.62F;
        float upperOffset = (float) (Math.PI / segments);
        float lowerOffset = -upperOffset;
        int[] crownColors = {PALE_CYAN, BRIGHT_CYAN, PALE_VIOLET, BRIGHT_CYAN};
        int[] upperColors = {0xFF9AF4F7, 0xFF54CBD9, 0xFFB6A0EA, 0xFF3CA5B8};
        int[] lowerColors = {0xFF418FA5, 0xFF7254B1, 0xFF286878, 0xFF58408D};
        int[] pointColors = {DEEP_CYAN, VIOLET, 0xFF174A57, DEEP_VIOLET};

        for (int i = 0; i < segments; i++) {
            float upperA1 = angle(i, segments, upperOffset);
            float upperA2 = angle(i + 1, segments, upperOffset);
            float waistA1 = angle(i, segments, 0.0F);
            float waistA2 = angle(i + 1, segments, 0.0F);
            float lowerA1 = angle(i, segments, lowerOffset);
            float lowerA2 = angle(i + 1, segments, lowerOffset);

            float upperX1 = cos(upperA1) * upperRadius;
            float upperZ1 = sin(upperA1) * upperRadius;
            float upperX2 = cos(upperA2) * upperRadius;
            float upperZ2 = sin(upperA2) * upperRadius;
            float waistX1 = cos(waistA1) * waistRadius;
            float waistZ1 = sin(waistA1) * waistRadius;
            float waistX2 = cos(waistA2) * waistRadius;
            float waistZ2 = sin(waistA2) * waistRadius;
            float lowerX1 = cos(lowerA1) * lowerRadius;
            float lowerZ1 = sin(lowerA1) * lowerRadius;
            float lowerX2 = cos(lowerA2) * lowerRadius;
            float lowerZ2 = sin(lowerA2) * lowerRadius;

            addTri(buffer, pose,
                    0.0F, topY, 0.0F,
                    upperX2, upperY, upperZ2,
                    upperX1, upperY, upperZ1,
                    crownColors[i % crownColors.length], light);
            addQuad(buffer, pose,
                    upperX1, upperY, upperZ1,
                    upperX2, upperY, upperZ2,
                    waistX2, waistY, waistZ2,
                    waistX1, waistY, waistZ1,
                    upperColors[i % upperColors.length], light);
            addQuad(buffer, pose,
                    waistX1, waistY, waistZ1,
                    waistX2, waistY, waistZ2,
                    lowerX2, lowerY, lowerZ2,
                    lowerX1, lowerY, lowerZ1,
                    lowerColors[i % lowerColors.length], light);
            addTri(buffer, pose,
                    0.0F, bottomY, 0.0F,
                    lowerX1, lowerY, lowerZ1,
                    lowerX2, lowerY, lowerZ2,
                    pointColors[i % pointColors.length], light);
        }
    }

    private static void drawRuneBase(VertexConsumer buffer, Matrix4f pose, int light) {
        drawSegmentedRing(buffer, pose, 0.49F, 0.046F, 0.035F, 16, 0.70F,
                DEEP_VIOLET, 0xFF171026, light);
        drawSegmentedRing(buffer, pose, 0.285F, 0.024F, 0.027F, 8, 0.58F,
                GOLD, DARK_GOLD, light);

        for (int i = 0; i < 8; i++) {
            float a = angle(i, 8, 0.0F);
            addRadialPrism(buffer, pose, a, 0.30F, 0.45F, 0.022F, 0.03F,
                    i % 2 == 0 ? DEEP_CYAN : VIOLET, DEEP_VIOLET, light);
            float runeX = cos(a) * 0.49F;
            float runeZ = sin(a) * 0.49F;
            drawOctahedron(buffer, pose, runeX, 0.035F, runeZ,
                    0.045F, 0.027F, GOLD, PALE_CYAN, DARK_GOLD, light);
        }
    }

    private static void drawOrbitShards(VertexConsumer buffer, Matrix4f pose, float age,
                                        float radius, int count, int bright, int shadow, int light) {
        float wave = (float) Math.sin(age * 0.09F) * 0.018F;
        for (int i = 0; i < count; i++) {
            float a = angle(i, count, 0.0F);
            float x = cos(a) * radius;
            float z = sin(a) * radius;
            float y = (i % 2 == 0 ? wave : -wave);
            drawOctahedron(buffer, pose, x, y, z, 0.052F, 0.095F,
                    i % 2 == 0 ? bright : PALE_VIOLET, PALE_CYAN, shadow, light);
        }
    }

    private static void drawSegmentedRing(VertexConsumer buffer, Matrix4f pose,
                                          float radius, float radialThickness, float height,
                                          int segments, float fill, int topColor, int sideColor, int light) {
        for (int i = 0; i < segments; i++) {
            float center = angle(i, segments, 0.0F);
            float halfArc = (float) Math.PI * 2.0F / segments * fill * 0.5F;
            addArcPrism(buffer, pose, radius, radialThickness, height,
                    center - halfArc, center + halfArc, topColor, sideColor, light);
        }
    }

    private static void addArcPrism(VertexConsumer buffer, Matrix4f pose,
                                    float radius, float radialThickness, float height,
                                    float a1, float a2, int topColor, int sideColor, int light) {
        float inner = radius - radialThickness;
        float outer = radius + radialThickness;
        float minY = -height * 0.5F;
        float maxY = height * 0.5F;
        float ix1 = cos(a1) * inner;
        float iz1 = sin(a1) * inner;
        float ix2 = cos(a2) * inner;
        float iz2 = sin(a2) * inner;
        float ox1 = cos(a1) * outer;
        float oz1 = sin(a1) * outer;
        float ox2 = cos(a2) * outer;
        float oz2 = sin(a2) * outer;

        addQuad(buffer, pose, ix1, maxY, iz1, ix2, maxY, iz2, ox2, maxY, oz2, ox1, maxY, oz1,
                topColor, light);
        addQuad(buffer, pose, ox1, minY, oz1, ox2, minY, oz2, ix2, minY, iz2, ix1, minY, iz1,
                sideColor, light);
        addQuad(buffer, pose, ox1, minY, oz1, ox1, maxY, oz1, ox2, maxY, oz2, ox2, minY, oz2,
                sideColor, light);
        addQuad(buffer, pose, ix2, minY, iz2, ix2, maxY, iz2, ix1, maxY, iz1, ix1, minY, iz1,
                sideColor, light);
        addQuad(buffer, pose, ix1, minY, iz1, ix1, maxY, iz1, ox1, maxY, oz1, ox1, minY, oz1,
                sideColor, light);
        addQuad(buffer, pose, ox2, minY, oz2, ox2, maxY, oz2, ix2, maxY, iz2, ix2, minY, iz2,
                sideColor, light);
    }

    private static void addRadialPrism(VertexConsumer buffer, Matrix4f pose, float angle,
                                       float innerRadius, float outerRadius, float halfWidth, float height,
                                       int topColor, int sideColor, int light) {
        float radialX = cos(angle);
        float radialZ = sin(angle);
        float tangentX = -radialZ * halfWidth;
        float tangentZ = radialX * halfWidth;
        float minY = -height * 0.5F;
        float maxY = height * 0.5F;
        float x1 = radialX * innerRadius + tangentX;
        float z1 = radialZ * innerRadius + tangentZ;
        float x2 = radialX * outerRadius + tangentX;
        float z2 = radialZ * outerRadius + tangentZ;
        float x3 = radialX * outerRadius - tangentX;
        float z3 = radialZ * outerRadius - tangentZ;
        float x4 = radialX * innerRadius - tangentX;
        float z4 = radialZ * innerRadius - tangentZ;

        addQuad(buffer, pose, x1, maxY, z1, x2, maxY, z2, x3, maxY, z3, x4, maxY, z4, topColor, light);
        addQuad(buffer, pose, x4, minY, z4, x3, minY, z3, x2, minY, z2, x1, minY, z1, sideColor, light);
        addQuad(buffer, pose, x1, minY, z1, x1, maxY, z1, x2, maxY, z2, x2, minY, z2, sideColor, light);
        addQuad(buffer, pose, x2, minY, z2, x2, maxY, z2, x3, maxY, z3, x3, minY, z3, sideColor, light);
        addQuad(buffer, pose, x3, minY, z3, x3, maxY, z3, x4, maxY, z4, x4, minY, z4, sideColor, light);
        addQuad(buffer, pose, x4, minY, z4, x4, maxY, z4, x1, maxY, z1, x1, minY, z1, sideColor, light);
    }

    private static void drawOctahedron(VertexConsumer buffer, Matrix4f pose,
                                       float centerX, float centerY, float centerZ,
                                       float radius, float halfHeight,
                                       int upperColor, int highlightColor, int lowerColor, int light) {
        for (int i = 0; i < 4; i++) {
            float a1 = angle(i, 4, (float) Math.PI * 0.25F);
            float a2 = angle(i + 1, 4, (float) Math.PI * 0.25F);
            float x1 = centerX + cos(a1) * radius;
            float z1 = centerZ + sin(a1) * radius;
            float x2 = centerX + cos(a2) * radius;
            float z2 = centerZ + sin(a2) * radius;
            addTri(buffer, pose,
                    centerX, centerY + halfHeight, centerZ,
                    x2, centerY, z2,
                    x1, centerY, z1,
                    i % 2 == 0 ? highlightColor : upperColor, light);
            addTri(buffer, pose,
                    centerX, centerY - halfHeight, centerZ,
                    x1, centerY, z1,
                    x2, centerY, z2,
                    lowerColor, light);
        }
    }

    private static float angle(int index, int segments, float offset) {
        return (float) (Math.PI * 2.0D * index / segments) + offset;
    }

    private static float cos(float angle) {
        return (float) Math.cos(angle);
    }

    private static float sin(float angle) {
        return (float) Math.sin(angle);
    }

    private static void addTri(VertexConsumer buffer, Matrix4f pose,
                               float x1, float y1, float z1,
                               float x2, float y2, float z2,
                               float x3, float y3, float z3,
                               int color, int light) {
        addQuad(buffer, pose, x1, y1, z1, x2, y2, z2, x3, y3, z3, x3, y3, z3, color, light);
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

    public static class State extends BlockEntityRenderState {
        private boolean visible;
        private float age;
    }
}
