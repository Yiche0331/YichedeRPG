package com.yichede.yichederrpg.client.renderer;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.yichede.yichederrpg.client.PesticideFrenzyRenderHandler;
import com.yichede.yichederrpg.client.model.HubRaidBossModel;
import com.yichede.yichederrpg.entity.HubRaidBossEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class HubRaidBossRenderer extends GeoEntityRenderer<HubRaidBossEntity, RpgGeoLivingRenderState> {
    public HubRaidBossRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new HubRaidBossModel());
        this.shadowRadius = 1.25F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(HubRaidBossEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }

    @Override
    public void extractRenderState(HubRaidBossEntity entity, RpgGeoLivingRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTicks) * 0.09F) * (entity.isEnraged() ? 0.035F : 0.018F);
        float frenzyScale = PesticideFrenzyRenderHandler.visualScale(entity);
        float base = entity.isEnraged() ? 1.22F : 1.14F;
        state.scaleX = base * pulse * frenzyScale;
        state.scaleY = base * frenzyScale;
        state.scaleZ = base * pulse * frenzyScale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoLivingRenderState> renderPass) {
        RpgGeoLivingRenderState state = renderPass.renderState();
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
