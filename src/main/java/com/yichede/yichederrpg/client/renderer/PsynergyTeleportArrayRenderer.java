package com.yichede.yichederrpg.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.blockentity.PsynergyTeleportArrayBlockEntity;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class PsynergyTeleportArrayRenderer implements BlockEntityRenderer<PsynergyTeleportArrayBlockEntity, PsynergyTeleportArrayRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public PsynergyTeleportArrayRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PsynergyTeleportArrayBlockEntity array, State state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(array, state, partialTicks, cameraPosition, breakProgress);
        Level level = array.getLevel();
        if (level == null) {
            state.visible = false;
            state.item.clear();
            return;
        }

        state.visible = true;
        state.broken = array.getBlockState().is(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get());
        state.age = level.getGameTime() + partialTicks;
        int seed = (int) array.getBlockPos().asLong();
        this.itemModelResolver.updateForTopItem(state.item, new ItemStack(ModItems.PSYNERGY_TELEPORT_CORE.get()),
                ItemDisplayContext.FIXED, level, null, seed);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (!state.visible || state.item.isEmpty()) {
            return;
        }

        float age = state.age;
        float bob = (float) Math.sin(age * 0.12F) * (state.broken ? 0.035F : 0.075F);
        float pulse = 0.96F + (float) Math.sin(age * 0.18F) * (state.broken ? 0.018F : 0.04F);
        float scale = state.broken ? 0.78F : 0.95F;

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.82D + bob, 0.5D);
        poseStack.rotateDegrees(Axis.YP, age * (state.broken ? 1.4F : 3.2F));
        poseStack.rotateDegrees(Axis.XP, 12.0F);
        poseStack.scale(scale * pulse, scale * pulse, scale * pulse);
        state.item.submit(poseStack, submitNodeCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private boolean visible;
        private boolean broken;
        private float age;
    }
}
