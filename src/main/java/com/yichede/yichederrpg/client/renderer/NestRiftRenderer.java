package com.yichede.yichederrpg.client.renderer;

import com.mojang.math.Axis;
import com.yichede.yichederrpg.client.model.NestRiftModel;
import com.yichede.yichederrpg.entity.NestRiftEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;

public class NestRiftRenderer extends GeoEntityRenderer<NestRiftEntity, RpgGeoEntityRenderState> {
    public NestRiftRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new NestRiftModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RpgGeoEntityRenderState createRenderState(NestRiftEntity animatable, Void relatedObject) {
        return new RpgGeoEntityRenderState();
    }

    @Override
    public RenderType getRenderType(RpgGeoEntityRenderState renderState, Identifier texture) {
        return RenderTypes.entityTranslucentEmissive(texture);
    }

    @Override
    public void extractRenderState(NestRiftEntity entity, RpgGeoEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        float scale = entity.getMode() == NestRiftEntity.MODE_EXIT ? 0.82F : 1.12F;
        if (!entity.isUnlocked() && entity.getMode() == NestRiftEntity.MODE_ENTRANCE) {
            scale *= 0.92F;
        }
        state.yRotDegrees = age * 2.0F;
        state.scaleX = scale;
        state.scaleY = scale;
        state.scaleZ = scale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoEntityRenderState> renderPass) {
        RpgGeoEntityRenderState state = renderPass.renderState();
        renderPass.poseStack().rotateDegrees(Axis.YP, state.yRotDegrees);
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
