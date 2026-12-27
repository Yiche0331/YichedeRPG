package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.BlizzardEffectEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class BlizzardEffectModel extends GeoModel<BlizzardEffectEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/blizzard_effect");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/block/packed_ice.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "effect/blizzard_effect");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(BlizzardEffectEntity animatable) {
        return ANIMATION;
    }
}
