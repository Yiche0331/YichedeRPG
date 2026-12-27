package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.model.BlizzardEffectModel;
import com.yichede.yichederrpg.entity.BlizzardEffectEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class BlizzardEffectRenderer extends GeoEntityRenderer<BlizzardEffectEntity, RpgGeoEntityRenderState> {
    public BlizzardEffectRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BlizzardEffectModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RpgGeoEntityRenderState createRenderState(BlizzardEffectEntity animatable, Void relatedObject) {
        return new RpgGeoEntityRenderState();
    }

    @Override
    public void extractRenderState(BlizzardEffectEntity entity, RpgGeoEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float scale = entity.getEffectScale();
        state.scaleX = 1.28F * scale;
        state.scaleY = 1.35F * scale;
        state.scaleZ = 1.28F * scale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoEntityRenderState> renderPass) {
        RpgGeoEntityRenderState state = renderPass.renderState();
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
