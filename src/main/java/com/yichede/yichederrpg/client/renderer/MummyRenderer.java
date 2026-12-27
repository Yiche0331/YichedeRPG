package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.PesticideFrenzyRenderHandler;
import com.yichede.yichederrpg.client.model.MummyModel;
import com.yichede.yichederrpg.entity.MummyEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class MummyRenderer extends GeoEntityRenderer<MummyEntity, RpgGeoLivingRenderState> {
    public MummyRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MummyModel());
        this.shadowRadius = 0.55F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(MummyEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }

    @Override
    public void extractRenderState(MummyEntity entity, RpgGeoLivingRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float scale = PesticideFrenzyRenderHandler.visualScale(entity);
        state.scaleX = scale;
        state.scaleY = scale;
        state.scaleZ = scale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoLivingRenderState> renderPass) {
        RpgGeoLivingRenderState state = renderPass.renderState();
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
