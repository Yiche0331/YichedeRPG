package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.blockentity.HerbEssenceExtractorBlockEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class HerbEssenceExtractorGeoModel extends GeoModel<HerbEssenceExtractorBlockEntity> {
    private static final Identifier MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/block/herb_essence_extractor");
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/item/spirit_machine_surface/herb_essence_extractor.png");
    private static final Identifier ANIMATION =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "block/herb_essence_extractor");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(HerbEssenceExtractorBlockEntity animatable) {
        return ANIMATION;
    }
}
