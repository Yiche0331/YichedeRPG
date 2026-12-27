package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.PesticideFrenzyRenderHandler;
import com.yichede.yichederrpg.client.model.NestEliteModel;
import com.yichede.yichederrpg.entity.NestEliteEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class NestEliteRenderer extends GeoEntityRenderer<NestEliteEntity, RpgGeoLivingRenderState> {
    public NestEliteRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new NestEliteModel());
        this.shadowRadius = 0.7F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(NestEliteEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }

    @Override
    public void extractRenderState(NestEliteEntity entity, RpgGeoLivingRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float scale = switch (entity.getVariant()) {
            case NestEliteEntity.VOID_CASTER -> 1.06F;
            case NestEliteEntity.STORM_HUNTER -> 1.02F;
            case NestEliteEntity.FROST_GOLEM -> 1.22F;
            default -> 1.15F;
        };
        scale *= PesticideFrenzyRenderHandler.visualScale(entity);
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
