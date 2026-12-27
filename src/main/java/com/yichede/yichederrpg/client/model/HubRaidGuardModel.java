package com.yichede.yichederrpg.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.HubRaidGuardEntity;
import net.minecraft.resources.Identifier;

public class HubRaidGuardModel extends GeoModel<HubRaidGuardEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/entity/hub_raid_guard");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/entity/hub_raid_guard.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "entity/hub_raid_guard");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(HubRaidGuardEntity animatable) {
        return ANIMATION;
    }
}
