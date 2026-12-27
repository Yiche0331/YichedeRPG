package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.alchemy.AlchemyFurnaceTier;
import com.yichede.yichederrpg.blockentity.AlchemyFurnaceBlockEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class AlchemyFurnaceGeoModel extends GeoModel<AlchemyFurnaceBlockEntity> {
    private static final DataTicket<AlchemyFurnaceTier> TIER =
            DataTickets.create("yichederrpg_alchemy_furnace_tier", AlchemyFurnaceTier.class);
    private static final Identifier MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/block/alchemy_furnace");
    private static final Identifier ANIMATION =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "block/alchemy_furnace");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        AlchemyFurnaceTier tier = renderState.getOrDefaultGeckolibData(TIER, AlchemyFurnaceTier.ROUGH);
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/block/" + tier.id() + "_reworked.png");
    }

    @Override
    public void addAdditionalStateData(AlchemyFurnaceBlockEntity animatable, Object relatedObject, GeoRenderState renderState) {
        renderState.addGeckolibData(TIER, animatable.tier());
    }

    @Override
    public Identifier getAnimationResource(AlchemyFurnaceBlockEntity animatable) {
        return ANIMATION;
    }
}
