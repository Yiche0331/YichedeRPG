package com.yichede.yichederrpg.client.renderer;

import com.geckolib.renderer.GeoEntityRenderer;
import com.yichede.yichederrpg.client.model.HubRaidGuardModel;
import com.yichede.yichederrpg.entity.HubRaidGuardEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class HubRaidGuardRenderer extends GeoEntityRenderer<HubRaidGuardEntity, RpgGeoLivingRenderState> {
    public HubRaidGuardRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new HubRaidGuardModel());
        this.shadowRadius = 0.45F;
    }

    @Override
    public RpgGeoLivingRenderState createRenderState(HubRaidGuardEntity animatable, Void relatedObject) {
        return new RpgGeoLivingRenderState();
    }
}
