package com.yichede.yichederrpg.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.HubRaidBossEntity;
import net.minecraft.resources.Identifier;

public class HubRaidBossModel extends GeoModel<HubRaidBossEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/entity/hub_raid_boss");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/entity/monster_surface/hub_raid_boss.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "entity/hub_raid_boss");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(HubRaidBossEntity animatable) {
        return ANIMATION;
    }
}
