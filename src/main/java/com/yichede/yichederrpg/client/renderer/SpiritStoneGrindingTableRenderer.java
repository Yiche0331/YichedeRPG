package com.yichede.yichederrpg.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import com.yichede.yichederrpg.blockentity.SpiritStoneGrindingTableBlockEntity;
import com.yichede.yichederrpg.client.model.SpiritStoneGrindingTableGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class SpiritStoneGrindingTableRenderer extends GeoBlockRenderer<SpiritStoneGrindingTableBlockEntity, BlockEntityRenderState> {
    public SpiritStoneGrindingTableRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new SpiritStoneGrindingTableGeoModel());
    }
}
