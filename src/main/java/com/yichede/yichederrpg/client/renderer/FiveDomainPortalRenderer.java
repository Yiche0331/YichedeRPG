package com.yichede.yichederrpg.client.renderer;

import com.mojang.math.Axis;
import com.yichede.yichederrpg.client.model.FiveDomainPortalModel;
import com.yichede.yichederrpg.entity.FiveDomainPortalEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class FiveDomainPortalRenderer extends GeoEntityRenderer<FiveDomainPortalEntity, RpgGeoEntityRenderState> {
    public FiveDomainPortalRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new FiveDomainPortalModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RpgGeoEntityRenderState createRenderState(FiveDomainPortalEntity animatable, Void relatedObject) {
        return new RpgGeoEntityRenderState();
    }

    @Override
    public void extractRenderState(FiveDomainPortalEntity entity, RpgGeoEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float pulse = 1.0F + (float) Math.sin(age * 0.12F) * 0.05F;
        state.yRotDegrees = age * 1.6F;
        state.scaleX = 1.05F * pulse;
        state.scaleY = 1.10F;
        state.scaleZ = 1.05F * pulse;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoEntityRenderState> renderPass) {
        RpgGeoEntityRenderState state = renderPass.renderState();
        renderPass.poseStack().rotateDegrees(Axis.YP, state.yRotDegrees);
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
