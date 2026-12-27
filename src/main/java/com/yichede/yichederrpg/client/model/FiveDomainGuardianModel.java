package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.FiveDomainGuardianEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.client.renderer.RpgGeoLivingRenderState;

public class FiveDomainGuardianModel extends GeoModel<FiveDomainGuardianEntity> {
    private static final String[] VARIANTS = {"plains", "frost", "desert", "nether", "end"};
    private static final Identifier[] MODELS = resources("geo/entity/five_domain_guardian_", "");
    private static final Identifier[] TEXTURES = resources("textures/entity/monster_surface/five_domain_guardian_", ".png");
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "entity/five_domain_guardian");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return MODELS[variant(renderState)];
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return TEXTURES[variant(renderState)];
    }

    @Override
    public Identifier getAnimationResource(FiveDomainGuardianEntity animatable) {
        return ANIMATION;
    }

    private static int variant(GeoRenderState state) {
        return state instanceof RpgGeoLivingRenderState rpgState
                ? Math.clamp(rpgState.bossVariant, 0, VARIANTS.length - 1)
                : 0;
    }

    private static Identifier[] resources(String prefix, String suffix) {
        Identifier[] resources = new Identifier[VARIANTS.length];
        for (int i = 0; i < VARIANTS.length; i++) {
            resources[i] = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, prefix + VARIANTS[i] + suffix);
        }
        return resources;
    }
}
