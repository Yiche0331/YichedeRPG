package com.yichede.yichederrpg.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import com.yichede.yichederrpg.blockentity.SpiritEnergyFurnaceBlockEntity;
import com.yichede.yichederrpg.client.model.SpiritEnergyFurnaceGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class SpiritEnergyFurnaceRenderer extends GeoBlockRenderer<SpiritEnergyFurnaceBlockEntity, BlockEntityRenderState> {
    public SpiritEnergyFurnaceRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new SpiritEnergyFurnaceGeoModel());
    }
}
