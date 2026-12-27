package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.blockentity.SpiritGatheringPlatformBlockEntity;
import com.yichede.yichederrpg.client.model.SpiritGatheringPlatformGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import com.geckolib.renderer.GeoBlockRenderer;

public class SpiritGatheringPlatformRenderer extends GeoBlockRenderer<SpiritGatheringPlatformBlockEntity, BlockEntityRenderState> {
    public SpiritGatheringPlatformRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new SpiritGatheringPlatformGeoModel());
    }
}
