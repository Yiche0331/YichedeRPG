package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.RiftWeaponEffectEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class RiftWeaponEffectModel extends GeoModel<RiftWeaponEffectEntity> {
    private static final DataTicket<Integer> EFFECT_TYPE =
            DataTickets.create("yichederrpg_rift_weapon_effect_type", Integer.class);
    private static final Identifier SLASH_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/rift_weapon_slash");
    private static final Identifier BURST_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/rift_weapon_burst");
    private static final Identifier IMPACT_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/rift_weapon_impact");
    private static final Identifier VORTEX_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/rift_weapon_vortex");
    private static final Identifier STAR_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/rift_weapon_star");
    private static final Identifier ANIMATION =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "effect/rift_weapon_effect");

    private static final Identifier AMETHYST =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/amethyst_block.png");
    private static final Identifier CRYING_OBSIDIAN =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/crying_obsidian.png");
    private static final Identifier END_STONE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/end_stone.png");
    private static final Identifier GOLD =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/gold_block.png");
    private static final Identifier DARK_PRISMARINE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/dark_prismarine.png");
    private static final Identifier DEEPSLATE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/deepslate_tiles.png");
    private static final Identifier BLACK_CONCRETE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/black_concrete.png");
    private static final Identifier SLIME =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/slime_block.png");
    private static final Identifier REDSTONE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/redstone_block.png");
    private static final Identifier SOUL_SAND =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/soul_sand.png");
    private static final Identifier ICE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/ice.png");
    private static final Identifier MAGMA =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/magma.png");
    private static final Identifier COPPER =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/copper_block.png");
    private static final Identifier SEA_LANTERN =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/sea_lantern.png");
    private static final Identifier DIAMOND =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/diamond_block.png");
    private static final Identifier EMERALD =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/emerald_block.png");
    private static final Identifier LAPIS =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/lapis_block.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return switch (effectType(renderState)) {
            case RiftWeaponEffectEntity.VOID_FAULT, RiftWeaponEffectEntity.ABYSS_ECHO,
                    RiftWeaponEffectEntity.GATEBREAKER, RiftWeaponEffectEntity.VENOMFANG,
                    RiftWeaponEffectEntity.BLOODTRACE_MARK, RiftWeaponEffectEntity.NIGHTCROW_EVADE,
                    RiftWeaponEffectEntity.APPRENTICE, RiftWeaponEffectEntity.PYROCORE,
                    RiftWeaponEffectEntity.FROSTSTAR, RiftWeaponEffectEntity.BLOODTHORN,
                    RiftWeaponEffectEntity.MIASMA_VINE -> BURST_MODEL;
            case RiftWeaponEffectEntity.STARFALL, RiftWeaponEffectEntity.JUDGMENT,
                    RiftWeaponEffectEntity.THUNDERCALL, RiftWeaponEffectEntity.ASTRAL,
                    RiftWeaponEffectEntity.FROSTMOON, RiftWeaponEffectEntity.THUNDERFEATHER,
                    RiftWeaponEffectEntity.DAWNSTAR -> STAR_MODEL;
            case RiftWeaponEffectEntity.TEMPEST, RiftWeaponEffectEntity.VOID_DRAW -> VORTEX_MODEL;
            case RiftWeaponEffectEntity.RIFT_JUDICATOR, RiftWeaponEffectEntity.BLOODTRACE_BURST,
                    RiftWeaponEffectEntity.NIGHTCROW_COUNTER, RiftWeaponEffectEntity.SOULBREAKER,
                    RiftWeaponEffectEntity.PHANTOM_FANG, RiftWeaponEffectEntity.SHADOWSTEP -> SLASH_MODEL;
            default -> IMPACT_MODEL;
        };
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return switch (effectType(renderState)) {
            case RiftWeaponEffectEntity.VOID_FAULT, RiftWeaponEffectEntity.VOID_DRAW -> CRYING_OBSIDIAN;
            case RiftWeaponEffectEntity.STARFALL, RiftWeaponEffectEntity.DAWNSTAR -> END_STONE;
            case RiftWeaponEffectEntity.JUDGMENT, RiftWeaponEffectEntity.ASTRAL -> GOLD;
            case RiftWeaponEffectEntity.ABYSS_ECHO -> DARK_PRISMARINE;
            case RiftWeaponEffectEntity.GATEBREAKER -> DEEPSLATE;
            case RiftWeaponEffectEntity.SHADOWSTEP, RiftWeaponEffectEntity.NIGHTCROW_EVADE,
                    RiftWeaponEffectEntity.NIGHTCROW_COUNTER -> BLACK_CONCRETE;
            case RiftWeaponEffectEntity.VENOMFANG, RiftWeaponEffectEntity.MIASMA_VINE -> SLIME;
            case RiftWeaponEffectEntity.BLOODTRACE_MARK, RiftWeaponEffectEntity.BLOODTRACE_BURST,
                    RiftWeaponEffectEntity.BLOODTHORN -> REDSTONE;
            case RiftWeaponEffectEntity.SOULBREAKER -> SOUL_SAND;
            case RiftWeaponEffectEntity.PYROCORE -> MAGMA;
            case RiftWeaponEffectEntity.THUNDERCALL, RiftWeaponEffectEntity.THUNDERFEATHER -> COPPER;
            case RiftWeaponEffectEntity.FROSTSTAR, RiftWeaponEffectEntity.FROSTMOON -> ICE;
            case RiftWeaponEffectEntity.TEMPEST -> SEA_LANTERN;
            case RiftWeaponEffectEntity.APPRENTICE -> LAPIS;
            case RiftWeaponEffectEntity.PHANTOM_FANG -> DIAMOND;
            case RiftWeaponEffectEntity.RIFT_JUDICATOR -> AMETHYST;
            default -> EMERALD;
        };
    }

    @Override
    public Identifier getAnimationResource(RiftWeaponEffectEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void addAdditionalStateData(RiftWeaponEffectEntity animatable, Object relatedObject, GeoRenderState renderState) {
        renderState.addGeckolibData(EFFECT_TYPE, animatable.getEffectType());
    }

    private static int effectType(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(EFFECT_TYPE, RiftWeaponEffectEntity.RIFT_JUDICATOR);
    }
}
