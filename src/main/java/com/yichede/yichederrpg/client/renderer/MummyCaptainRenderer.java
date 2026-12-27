package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.PesticideFrenzyRenderHandler;
import com.yichede.yichederrpg.client.model.MummyCaptainModel;
import com.yichede.yichederrpg.entity.MummyCaptainEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class MummyCaptainRenderer extends GeoEntityRenderer<MummyCaptainEntity, RpgGeoLivingRenderState> {
    public MummyCaptainRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MummyCaptainModel());
        this.shadowRadius = 0.65F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(MummyCaptainEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }

    @Override
    public void extractRenderState(MummyCaptainEntity entity, RpgGeoLivingRenderState state, float partialTicks) {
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
