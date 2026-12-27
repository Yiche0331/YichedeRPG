package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.FiveDomainPortalEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class FiveDomainPortalModel extends GeoModel<FiveDomainPortalEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/five_domain_portal");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/block/nether_portal.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "effect/five_domain_portal");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(FiveDomainPortalEntity animatable) {
        return ANIMATION;
    }
}
