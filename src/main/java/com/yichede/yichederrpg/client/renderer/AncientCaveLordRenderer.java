package com.yichede.yichederrpg.client.renderer;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.yichede.yichederrpg.client.PesticideFrenzyRenderHandler;
import com.yichede.yichederrpg.client.model.AncientCaveLordModel;
import com.yichede.yichederrpg.entity.AncientCaveLordEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class AncientCaveLordRenderer extends GeoEntityRenderer<AncientCaveLordEntity, RpgGeoLivingRenderState> {
    public AncientCaveLordRenderer(EntityRendererProvider.Context context) {
        super(context, new AncientCaveLordModel());
        this.shadowRadius = 0.9F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(AncientCaveLordEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }

    @Override
    public void extractRenderState(AncientCaveLordEntity entity, RpgGeoLivingRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTicks) * 0.085F) * 0.018F;
        float frenzyScale = PesticideFrenzyRenderHandler.visualScale(entity);
        state.scaleX = 1.08F * pulse * frenzyScale;
        state.scaleY = 1.08F * frenzyScale;
        state.scaleZ = 1.08F * pulse * frenzyScale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoLivingRenderState> renderPass) {
        RpgGeoLivingRenderState state = renderPass.renderState();
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
