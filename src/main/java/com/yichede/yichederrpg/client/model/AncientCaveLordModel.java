package com.yichede.yichederrpg.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.AncientCaveLordEntity;
import net.minecraft.resources.Identifier;

public class AncientCaveLordModel extends GeoModel<AncientCaveLordEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/entity/ancient_cave_lord");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/entity/monster_surface/ancient_cave_lord.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "entity/ancient_cave_lord");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(AncientCaveLordEntity animatable) {
        return ANIMATION;
    }
}
