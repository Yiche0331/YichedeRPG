package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.PesticideFrenzyRenderHandler;
import com.yichede.yichederrpg.client.model.FiveDomainGuardianModel;
import com.yichede.yichederrpg.entity.FiveDomainGuardianEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class FiveDomainGuardianRenderer extends GeoEntityRenderer<FiveDomainGuardianEntity, RpgGeoLivingRenderState> {
    public FiveDomainGuardianRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new FiveDomainGuardianModel());
        this.shadowRadius = 1.05F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(FiveDomainGuardianEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }

    @Override
    public void extractRenderState(FiveDomainGuardianEntity entity, RpgGeoLivingRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTicks) * 0.08F) * 0.015F;
        float frenzyScale = PesticideFrenzyRenderHandler.visualScale(entity);
        state.bossVariant = entity.getDomain();
        state.scaleX = 1.12F * pulse * frenzyScale;
        state.scaleY = 1.12F * frenzyScale;
        state.scaleZ = 1.12F * pulse * frenzyScale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoLivingRenderState> renderPass) {
        RpgGeoLivingRenderState state = renderPass.renderState();
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
