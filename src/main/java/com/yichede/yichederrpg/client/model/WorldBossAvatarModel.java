package com.yichede.yichederrpg.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.WorldBossAvatarEntity;
import net.minecraft.resources.Identifier;

public class WorldBossAvatarModel extends GeoModel<WorldBossAvatarEntity> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "geo/entity/world_boss_avatar");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "textures/entity/monster_surface/world_boss_avatar.png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "entity/world_boss_avatar");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(WorldBossAvatarEntity animatable) {
        return ANIMATION;
    }
}
