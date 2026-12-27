package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.model.RiftWeaponEffectModel;
import com.yichede.yichederrpg.entity.RiftWeaponEffectEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class RiftWeaponEffectRenderer extends GeoEntityRenderer<RiftWeaponEffectEntity, RpgGeoEntityRenderState> {
    public RiftWeaponEffectRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new RiftWeaponEffectModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RpgGeoEntityRenderState createRenderState(RiftWeaponEffectEntity animatable, Void relatedObject) {
        return new RpgGeoEntityRenderState();
    }

    @Override
    public void extractRenderState(RiftWeaponEffectEntity entity, RpgGeoEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float scale = entity.getEffectScale();
        state.scaleX = scale;
        state.scaleY = scale;
        state.scaleZ = scale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoEntityRenderState> renderPass) {
        RpgGeoEntityRenderState state = renderPass.renderState();
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
