package com.yichede.yichederrpg.client.renderer;

import com.mojang.math.Axis;
import com.yichede.yichederrpg.client.model.MeteorGeoModel;
import com.yichede.yichederrpg.entity.MeteorEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class MeteorGeoRenderer extends GeoEntityRenderer<MeteorEntity, RpgGeoEntityRenderState> {
    public MeteorGeoRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MeteorGeoModel());
        this.shadowRadius = 0.35F;
    }

    @Override
    public RpgGeoEntityRenderState createRenderState(MeteorEntity animatable, Void relatedObject) {
        return new RpgGeoEntityRenderState();
    }

    @Override
    public void extractRenderState(MeteorEntity entity, RpgGeoEntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float age = entity.tickCount + partialTicks;
        state.yRotDegrees = age * 13.0F;
        state.xRotDegrees = 28.0F + age * 9.0F;
        state.zRotDegrees = age * 5.0F;
        state.scaleX = 1.35F;
        state.scaleY = 1.35F;
        state.scaleZ = 1.35F;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoEntityRenderState> renderPass) {
        RpgGeoEntityRenderState state = renderPass.renderState();
        renderPass.poseStack().rotateDegrees(Axis.YP, state.yRotDegrees);
        renderPass.poseStack().rotateDegrees(Axis.XP, state.xRotDegrees);
        renderPass.poseStack().rotateDegrees(Axis.ZP, state.zRotDegrees);
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
