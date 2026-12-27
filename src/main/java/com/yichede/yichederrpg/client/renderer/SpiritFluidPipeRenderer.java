package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yichede.yichederrpg.block.SpiritFluidPipeBlock;
import com.yichede.yichederrpg.blockentity.SpiritFluidPipeBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public class SpiritFluidPipeRenderer
        implements BlockEntityRenderer<SpiritFluidPipeBlockEntity, SpiritFluidPipeRenderer.State> {
    private static final float INNER_MIN = 6.25F / 16.0F;
    private static final float INNER_MAX = 9.75F / 16.0F;
    private static final float END_INSET = 0.015F;

    public SpiritFluidPipeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SpiritFluidPipeBlockEntity pipe, State state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
        BlockState blockState = pipe.getBlockState();
        state.color = pipe.flowColor();
        state.age = pipe.getLevel() == null ? 0.0F : pipe.getLevel().getGameTime() + partialTicks;
        state.down = blockState.getValue(SpiritFluidPipeBlock.DOWN);
        state.up = blockState.getValue(SpiritFluidPipeBlock.UP);
        state.north = blockState.getValue(SpiritFluidPipeBlock.NORTH);
        state.south = blockState.getValue(SpiritFluidPipeBlock.SOUTH);
        state.west = blockState.getValue(SpiritFluidPipeBlock.WEST);
        state.east = blockState.getValue(SpiritFluidPipeBlock.EAST);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.color == 0) return;
        int color = pulse(state.color, state.age);
        collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, buffer) -> {
            Matrix4f matrix = pose.pose();
            drawBox(buffer, matrix, INNER_MIN, INNER_MIN, INNER_MIN, INNER_MAX, INNER_MAX, INNER_MAX, color);
            if (state.down) drawBox(buffer, matrix, INNER_MIN, END_INSET, INNER_MIN, INNER_MAX, INNER_MIN, INNER_MAX, color);
            if (state.up) drawBox(buffer, matrix, INNER_MIN, INNER_MAX, INNER_MIN, INNER_MAX, 1.0F - END_INSET, INNER_MAX, color);
            if (state.north) drawBox(buffer, matrix, INNER_MIN, INNER_MIN, END_INSET, INNER_MAX, INNER_MAX, INNER_MIN, color);
            if (state.south) drawBox(buffer, matrix, INNER_MIN, INNER_MIN, INNER_MAX, INNER_MAX, INNER_MAX, 1.0F - END_INSET, color);
            if (state.west) drawBox(buffer, matrix, END_INSET, INNER_MIN, INNER_MIN, INNER_MIN, INNER_MAX, INNER_MAX, color);
            if (state.east) drawBox(buffer, matrix, INNER_MAX, INNER_MIN, INNER_MIN, 1.0F - END_INSET, INNER_MAX, INNER_MAX, color);
        });
    }

    private static int pulse(int color, float age) {
        float strength = 0.86F + (float) Math.sin(age * 0.28F) * 0.14F;
        int red = Math.min(255, Math.round(((color >> 16) & 0xFF) * strength));
        int green = Math.min(255, Math.round(((color >> 8) & 0xFF) * strength));
        int blue = Math.min(255, Math.round((color & 0xFF) * strength));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static void drawBox(VertexConsumer buffer, Matrix4f pose,
            float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int color) {
        int light = LightCoordsUtil.FULL_BRIGHT;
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
        private int color;
        private float age;
        private boolean down;
        private boolean up;
        private boolean north;
        private boolean south;
        private boolean west;
        private boolean east;
    }
}
