package com.yichede.yichederrpg.client.renderer;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.yichede.yichederrpg.client.model.WorldBossAvatarModel;
import com.yichede.yichederrpg.entity.WorldBossAvatarEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class WorldBossAvatarRenderer extends GeoEntityRenderer<WorldBossAvatarEntity, RpgGeoLivingRenderState> {
    public WorldBossAvatarRenderer(EntityRendererProvider.Context context) {
        super(context, new WorldBossAvatarModel());
        shadowRadius = 1.15F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(WorldBossAvatarEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }

    @Override
    public void extractRenderState(WorldBossAvatarEntity entity, RpgGeoLivingRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        float pulse = 1.0F + (float) Math.sin((entity.tickCount + partialTicks) * 0.08F) * 0.018F;
        float cloneScale = entity.isClone() ? 0.88F : 1.0F;
        state.scaleX = 1.18F * pulse * cloneScale;
        state.scaleY = 1.18F * cloneScale;
        state.scaleZ = 1.18F * pulse * cloneScale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoLivingRenderState> renderPass) {
        RpgGeoLivingRenderState state = renderPass.renderState();
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
