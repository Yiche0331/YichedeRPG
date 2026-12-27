package com.yichede.yichederrpg.warship.client;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.warship.WarshipWeaponBlockEntity;
import com.yichede.yichederrpg.warship.WarshipWeaponType;
import net.minecraft.resources.Identifier;

public final class WarshipWeaponBlockModel extends GeoModel<WarshipWeaponBlockEntity> {
    private static final DataTicket<WarshipWeaponType> WEAPON_TYPE =
            DataTickets.create("yichederrpg_warship_weapon_block_type", WarshipWeaponType.class);
    private static final Identifier ANIMATION = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "warship/warship_weapon");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        WarshipWeaponType type = renderState.getOrDefaultGeckolibData(
                WEAPON_TYPE, WarshipWeaponType.PULSE_CANNON);
        return Identifier.fromNamespaceAndPath(
                YiCheDeRPG.MOD_ID, "geo/warship/" + type.id());
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        WarshipWeaponType type = renderState.getOrDefaultGeckolibData(
                WEAPON_TYPE, WarshipWeaponType.PULSE_CANNON);
        return Identifier.fromNamespaceAndPath(
                YiCheDeRPG.MOD_ID, "textures/block/warship_surface/warship_" + type.id() + ".png");
    }

    @Override
    public Identifier getAnimationResource(WarshipWeaponBlockEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void addAdditionalStateData(WarshipWeaponBlockEntity animatable, Object relatedObject,
                                       GeoRenderState renderState) {
        renderState.addGeckolibData(WEAPON_TYPE, animatable.weaponType());
    }
}
