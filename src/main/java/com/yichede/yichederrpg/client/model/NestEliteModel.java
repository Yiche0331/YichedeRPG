package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.NestEliteEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class NestEliteModel extends GeoModel<NestEliteEntity> {
    private static final DataTicket<Integer> VARIANT =
            DataTickets.create("yichederrpg_nest_elite_variant", Integer.class);
    private static final Identifier BRUTE_MODEL = model("nest_elite_brute");
    private static final Identifier CASTER_MODEL = model("nest_elite_void_caster");
    private static final Identifier HUNTER_MODEL = model("nest_elite_storm_hunter");
    private static final Identifier GOLEM_MODEL = model("nest_elite_frost_golem");
    private static final Identifier BRUTE_TEXTURE = texture("nest_elite_brute");
    private static final Identifier CASTER_TEXTURE = texture("nest_elite_void_caster");
    private static final Identifier HUNTER_TEXTURE = texture("nest_elite_storm_hunter");
    private static final Identifier GOLEM_TEXTURE = texture("nest_elite_frost_golem");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "entity/nest_elite");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return switch (variant(renderState)) {
            case NestEliteEntity.VOID_CASTER -> CASTER_MODEL;
            case NestEliteEntity.STORM_HUNTER -> HUNTER_MODEL;
            case NestEliteEntity.FROST_GOLEM -> GOLEM_MODEL;
            default -> BRUTE_MODEL;
        };
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return switch (variant(renderState)) {
            case NestEliteEntity.VOID_CASTER -> CASTER_TEXTURE;
            case NestEliteEntity.STORM_HUNTER -> HUNTER_TEXTURE;
            case NestEliteEntity.FROST_GOLEM -> GOLEM_TEXTURE;
            default -> BRUTE_TEXTURE;
        };
    }

    @Override
    public Identifier getAnimationResource(NestEliteEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void addAdditionalStateData(NestEliteEntity animatable, Object relatedObject, GeoRenderState renderState) {
        renderState.addGeckolibData(VARIANT, animatable.getVariant());
    }

    private static Identifier model(String name) {
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/entity/" + name);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "textures/entity/monster_surface/" + name + ".png");
    }

    private static int variant(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(VARIANT, NestEliteEntity.BRUTE);
    }
}
