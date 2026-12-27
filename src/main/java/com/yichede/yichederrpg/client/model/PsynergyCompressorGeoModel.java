package com.yichede.yichederrpg.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.storage.PsynergyCompressorBlockEntity;
import net.minecraft.resources.Identifier;

public class PsynergyCompressorGeoModel extends GeoModel<PsynergyCompressorBlockEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "geo/block/psynergy_compressor");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "textures/item/spirit_machine_surface/psynergy_compressor.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "block/psynergy_compressor");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(PsynergyCompressorBlockEntity animatable) {
        return ANIMATION;
    }
}
