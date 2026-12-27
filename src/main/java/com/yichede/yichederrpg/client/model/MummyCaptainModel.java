package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.MummyCaptainEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class MummyCaptainModel extends GeoModel<MummyCaptainEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/entity/mummy_captain");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/entity/monster_surface/mummy_captain.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "entity/mummy_captain");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(MummyCaptainEntity animatable) {
        return ANIMATION;
    }
}
