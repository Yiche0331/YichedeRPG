package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.model.WarriorSkillEffectModel;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class WarriorSkillEffectRenderer extends GeoEntityRenderer<WarriorSkillEffectEntity, RpgGeoEntityRenderState> {
    public WarriorSkillEffectRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new WarriorSkillEffectModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RpgGeoEntityRenderState createRenderState(WarriorSkillEffectEntity animatable, Void relatedObject) {
        return new RpgGeoEntityRenderState();
    }

    @Override
    public void extractRenderState(WarriorSkillEffectEntity entity, RpgGeoEntityRenderState state, float partialTicks) {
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
