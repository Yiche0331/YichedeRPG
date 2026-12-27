package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.blockentity.SpiritGatheringPlatformBlockEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class SpiritGatheringPlatformGeoModel extends GeoModel<SpiritGatheringPlatformBlockEntity> {
    private static final Identifier MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/block/spirit_gathering_platform");
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/block/spirit_gathering_platform_effects.png");
    private static final Identifier ANIMATION =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "block/spirit_gathering_platform");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(SpiritGatheringPlatformBlockEntity animatable) {
        return ANIMATION;
    }
}
