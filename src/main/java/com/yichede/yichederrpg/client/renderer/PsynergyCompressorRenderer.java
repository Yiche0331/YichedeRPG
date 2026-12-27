package com.yichede.yichederrpg.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import com.yichede.yichederrpg.client.model.PsynergyCompressorGeoModel;
import com.yichede.yichederrpg.storage.PsynergyCompressorBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class PsynergyCompressorRenderer extends GeoBlockRenderer<PsynergyCompressorBlockEntity, BlockEntityRenderState> {
    public PsynergyCompressorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new PsynergyCompressorGeoModel());
    }
}
