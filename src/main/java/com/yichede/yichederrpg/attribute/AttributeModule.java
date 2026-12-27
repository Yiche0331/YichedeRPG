package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.attribute.IAttributeAPI;
import com.yichede.yichederrpg.core.EventModule;
import net.minecraft.network.chat.Component;

import java.util.Map;

public class AttributeModule extends EventModule {
    
    public static final String MODULE_ID = "attributes";
    
    private AttributeAPIImpl api;
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("載入屬性系統...");
        
        // 初始化 API
        api = new AttributeAPIImpl();
        
        // 註冊預設屬性
        registerDefaultAttributes();
        
        // 註冊事件處理器
        registerHandler(new AttributeEventHandler(api));
        registerHandler(new DefenseEventHandler(api));
        registerHandler(new LifestealEventHandler(api));
        registerHandler(new ThornsEventHandler(api));
        
        YiCheDeRPG.LOGGER.info("屬性系統載入完成！");
    }
    
    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(IAttributeAPI.class, api);
    }
    
    public AttributeAPIImpl getApi() {
        return api;
    }
    
    private void registerDefaultAttributes() {
        // 主要屬性
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.primary(
                AttributeTypes.STRENGTH, Component.translatable("attribute.yichederrpg.strength"), 1));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.primary(
                AttributeTypes.AGILITY, Component.translatable("attribute.yichederrpg.agility"), 1));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.primary(
                AttributeTypes.VITALITY, Component.translatable("attribute.yichederrpg.vitality"), 1));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.primary(
                AttributeTypes.INTELLIGENCE, Component.translatable("attribute.yichederrpg.intelligence"), 1));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.primary(
                AttributeTypes.LUCK, Component.translatable("attribute.yichederrpg.luck"), 1));
        
        // 衍生屬性
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.MAX_HEALTH, Component.translatable("attribute.yichederrpg.max_health"), 20,
                "20 + (vitality * 3)"));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.MAX_MANA, Component.translatable("attribute.yichederrpg.max_mana"), 50,
                "50 + (intelligence * 10)"));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.MAX_STAMINA, Component.translatable("attribute.yichederrpg.max_stamina"), 50,
                "50 + (vitality * 2)"));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.PHYSICAL_ATTACK, Component.translatable("attribute.yichederrpg.physical_attack"), 0,
                "strength * 0.5"));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.MAGIC_ATTACK, Component.translatable("attribute.yichederrpg.magic_attack"), 0,
                "intelligence * 4"));
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.EVASION_RATE, Component.translatable("attribute.yichederrpg.evasion_rate"), 0,
                0, 70, false, "0"));
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.CRIT_RATE, Component.translatable("attribute.yichederrpg.crit_rate"), 5,
                0, 100, false, "0")); // CombatBalance supplies the diminishing luck contribution.
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.CRIT_DAMAGE, Component.translatable("attribute.yichederrpg.crit_damage"), 200,
                "0")); // CombatBalance; equipment modifiers applied afterward.
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.ATTACK_SPEED, Component.translatable("attribute.yichederrpg.attack_speed"), 0,
                0, 100, false, "0")); // CombatBalance agility curve; final cap 100%.
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.MOVE_SPEED, Component.translatable("attribute.yichederrpg.move_speed"), 0,
                0, 40, false, "0")); // CombatBalance agility curve; final cap 40%.
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.COOLDOWN_REDUCTION, Component.translatable("attribute.yichederrpg.cooldown_reduction"), 0,
                0, 80, false, "0")); // CombatBalance intelligence curve; final cap 80%.
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.BOW_DRAW_SPEED, Component.translatable("attribute.yichederrpg.bow_draw_speed"), 0,
                0, 200, false, "0"));
        
        // AttributeAPIImpl derives mitigation from the displayed defense; final cap 90%.
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.PHYSICAL_REDUCTION, Component.translatable("attribute.yichederrpg.physical_reduction"), 0,
                0, 90, false, "0"));
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.MAGIC_REDUCTION, Component.translatable("attribute.yichederrpg.magic_reduction"), 0,
                0, 90, false, "0"));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.DEFENSE, Component.translatable("attribute.yichederrpg.defense"), 0,
                "0"));
        api.registerAttribute(com.yichede.yichederrpg.api.attribute.AttributeDefinition.derived(
                AttributeTypes.MAGIC_DEFENSE, Component.translatable("attribute.yichederrpg.magic_defense"), 0,
                "0"));

        // 物理吸血（%）
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.PHYSICAL_LIFESTEAL, Component.translatable("attribute.yichederrpg.physical_lifesteal"), 0,
                0, 100, false, "0"));
        // 魔法吸血（%）
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.MAGIC_LIFESTEAL, Component.translatable("attribute.yichederrpg.magic_lifesteal"), 0,
                0, 100, false, "0"));
        // 全域吸血（%）：同時加到物理 / 魔法吸血
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.GLOBAL_LIFESTEAL, Component.translatable("attribute.yichederrpg.global_lifesteal"), 0,
                0, 100, false, "0"));
        // 穿透（%）
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.PHYSICAL_PENETRATION, Component.translatable("attribute.yichederrpg.physical_penetration"), 0,
                0, 60, false, "0"));
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.MAGIC_PENETRATION, Component.translatable("attribute.yichederrpg.magic_penetration"), 0,
                0, 60, false, "0"));
        // 荊棘（% 最終傷害反擊）
        api.registerAttribute(new com.yichede.yichederrpg.api.attribute.AttributeDefinition(
                AttributeTypes.THORNS, Component.translatable("attribute.yichederrpg.thorns"), 0,
                0, 50, false, "0"));
        
        YiCheDeRPG.LOGGER.debug("已註冊 {} 個屬性", api.getRegisteredAttributes().size());
    }
}

