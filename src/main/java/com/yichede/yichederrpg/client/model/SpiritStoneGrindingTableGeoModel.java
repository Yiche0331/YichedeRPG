package com.yichede.yichederrpg.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.blockentity.SpiritStoneGrindingTableBlockEntity;
import net.minecraft.resources.Identifier;

public class SpiritStoneGrindingTableGeoModel extends GeoModel<SpiritStoneGrindingTableBlockEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "geo/block/spirit_stone_grinding_table");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "textures/item/spirit_machine_surface/spirit_stone_grinding_table.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "block/spirit_stone_grinding_table");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(SpiritStoneGrindingTableBlockEntity animatable) {
        return ANIMATION;
    }
}
