package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.blockentity.FiveDomainAltarBlockEntity;
import com.yichede.yichederrpg.fivedomain.FiveDomainCoreType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class FiveDomainAltarRenderer implements BlockEntityRenderer<FiveDomainAltarBlockEntity, FiveDomainAltarRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public FiveDomainAltarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FiveDomainAltarBlockEntity altar, State state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(altar, state, partialTicks, cameraPosition, breakProgress);
        FiveDomainCoreType core = altar.getInsertedCore();
        if (core == null || altar.getLevel() == null) {
            state.hasCore = false;
            state.item.clear();
            return;
        }

        state.hasCore = true;
        state.age = altar.getLevel().getGameTime() + partialTicks;
        int seed = (int) altar.getBlockPos().asLong();
        this.itemModelResolver.updateForTopItem(state.item, core.stack(), ItemDisplayContext.GROUND, altar.getLevel(), null, seed);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (!state.hasCore || state.item.isEmpty()) {
            return;
        }

        float age = state.age;
        float bob = (float) Math.sin(age * 0.12F) * 0.035F;

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.22D + bob, 0.5D);
        poseStack.rotateDegrees(Axis.YP, age * 3.0F);
        poseStack.scale(0.62F, 0.62F, 0.62F);
        state.item.submit(poseStack, submitNodeCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private boolean hasCore;
        private float age;
    }
}
