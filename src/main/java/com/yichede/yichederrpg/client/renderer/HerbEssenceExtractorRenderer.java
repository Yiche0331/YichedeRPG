package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.blockentity.HerbEssenceExtractorBlockEntity;
import com.yichede.yichederrpg.client.model.HerbEssenceExtractorGeoModel;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import com.geckolib.renderer.GeoBlockRenderer;

public class HerbEssenceExtractorRenderer extends GeoBlockRenderer<HerbEssenceExtractorBlockEntity, BlockEntityRenderState> {
    public HerbEssenceExtractorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new HerbEssenceExtractorGeoModel());
    }
}
