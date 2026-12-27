package com.yichede.yichederrpg.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.blockentity.SpiritEnergyFurnaceBlockEntity;
import net.minecraft.resources.Identifier;

public class SpiritEnergyFurnaceGeoModel extends GeoModel<SpiritEnergyFurnaceBlockEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "geo/block/spirit_energy_furnace");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "textures/item/spirit_machine_surface/spirit_energy_furnace.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "block/spirit_energy_furnace");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(SpiritEnergyFurnaceBlockEntity animatable) {
        return ANIMATION;
    }
}
