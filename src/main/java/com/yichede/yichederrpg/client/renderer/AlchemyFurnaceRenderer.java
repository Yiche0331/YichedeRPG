package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.client.model.AlchemyFurnaceGeoModel;
import com.yichede.yichederrpg.blockentity.AlchemyFurnaceBlockEntity;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import com.geckolib.renderer.GeoBlockRenderer;
import org.jspecify.annotations.Nullable;

public class AlchemyFurnaceRenderer extends GeoBlockRenderer<AlchemyFurnaceBlockEntity, RpgGeoBlockRenderState> {
    public AlchemyFurnaceRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new AlchemyFurnaceGeoModel());
    }

    @Override
    public RpgGeoBlockRenderState createRenderState() {
        return new RpgGeoBlockRenderState();
    }

    @Override
    public void extractRenderState(AlchemyFurnaceBlockEntity blockEntity, RpgGeoBlockRenderState state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        int damage = blockEntity.furnaceDamage();
        float scale = 0.58F + damage * 0.035F;
        // Anchor the animated y=16 sigil just above the tallest finial at every damage stage.
        state.translateY = 1.04F - scale;
        state.scaleX = scale;
        state.scaleY = scale;
        state.scaleZ = scale;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<RpgGeoBlockRenderState> renderPass) {
        RpgGeoBlockRenderState state = renderPass.renderState();
        renderPass.poseStack().translate(0.0D, state.translateY, 0.0D);
        renderPass.poseStack().scale(state.scaleX, state.scaleY, state.scaleZ);
        super.adjustRenderPose(renderPass);
    }
}
