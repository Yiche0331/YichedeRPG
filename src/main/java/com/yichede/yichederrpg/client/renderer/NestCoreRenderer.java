package com.yichede.yichederrpg.client.renderer;

import com.mojang.math.Axis;
import com.yichede.yichederrpg.client.model.NestCoreModel;
import com.yichede.yichederrpg.entity.NestCoreEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class NestCoreRenderer extends GeoEntityRenderer<NestCoreEntity, RpgGeoEntityRenderState> {
    public NestCoreRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new NestCoreModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RpgGeoEntityRenderState createRenderState(NestCoreEntity animatable, Void relatedObject) {
        return new RpgGeoEntityRenderState();
    }

    @Override
    public void extractRenderState(NestCoreEntity entity, RpgGeoEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float pulse = entity.isVulnerable()
                ? 1.0F + (float) Math.sin(age * 0.18F) * 0.045F
                : 0.96F + (float) Math.sin(age * 0.10F) * 0.025F;
        state.yRotDegrees = age * 3.5F;
        state.scaleX = pulse;
        state.scaleY = pulse;
        state.scaleZ = pulse;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoEntityRenderState> renderPass) {
        RpgGeoEntityRenderState state = renderPass.renderState();
        renderPass.poseStack().rotateDegrees(Axis.YP, state.yRotDegrees);
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
