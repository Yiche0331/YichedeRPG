package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.MeteorEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class MeteorGeoModel extends GeoModel<MeteorEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/meteor_spell");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/block/magma.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "effect/meteor_spell");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(MeteorEntity animatable) {
        return ANIMATION;
    }
}
