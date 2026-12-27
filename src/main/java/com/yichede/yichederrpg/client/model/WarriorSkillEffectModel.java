package com.yichede.yichederrpg.client.model;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.WarriorSkillEffectEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class WarriorSkillEffectModel extends GeoModel<WarriorSkillEffectEntity> {
    private static final DataTicket<Integer> EFFECT_TYPE =
            DataTickets.create("yichederrpg_warrior_effect_type", Integer.class);
    private static final Identifier SLASH_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/warrior_slash");
    private static final Identifier CHARGE_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/warrior_charge");
    private static final Identifier GROUND_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/warrior_ground_cleave");
    private static final Identifier WHIRLWIND_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/warrior_whirlwind");
    private static final Identifier AURA_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/warrior_aura");
    private static final Identifier IRONWALL_MODEL =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "geo/effect/warrior_ironwall");
    private static final Identifier ANIMATION =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "effect/warrior_skill_effect");

    private static final Identifier IRON =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/iron_block.png");
    private static final Identifier ANVIL =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/deepslate.png");
    private static final Identifier REDSTONE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/redstone_block.png");
    private static final Identifier GOLD =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/gold_block.png");
    private static final Identifier DEEPSLATE =
            Identifier.fromNamespaceAndPath("minecraft", "textures/block/deepslate_tiles.png");

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return switch (effectType(renderState)) {
            case WarriorSkillEffectEntity.CHARGE_SLASH -> CHARGE_MODEL;
            case WarriorSkillEffectEntity.GROUND_CLEAVE -> GROUND_MODEL;
            case WarriorSkillEffectEntity.WHIRLWIND_SLASH -> WHIRLWIND_MODEL;
            case WarriorSkillEffectEntity.BATTLE_CRY -> AURA_MODEL;
            case WarriorSkillEffectEntity.IRONWALL_STANCE -> IRONWALL_MODEL;
            default -> SLASH_MODEL;
        };
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return switch (effectType(renderState)) {
            case WarriorSkillEffectEntity.SUNDER_SLASH -> ANVIL;
            case WarriorSkillEffectEntity.GROUND_CLEAVE -> DEEPSLATE;
            case WarriorSkillEffectEntity.BATTLE_CRY -> GOLD;
            case WarriorSkillEffectEntity.EXECUTE_SLASH -> REDSTONE;
            default -> IRON;
        };
    }

    @Override
    public Identifier getAnimationResource(WarriorSkillEffectEntity animatable) {
        return ANIMATION;
    }

    @Override
    public void addAdditionalStateData(WarriorSkillEffectEntity animatable, Object relatedObject, GeoRenderState renderState) {
        renderState.addGeckolibData(EFFECT_TYPE, animatable.getEffectType());
    }

    private static int effectType(GeoRenderState renderState) {
        return renderState.getOrDefaultGeckolibData(EFFECT_TYPE, WarriorSkillEffectEntity.MIGHTY_STRIKE);
    }
}
