package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryAttributeApplier;
import com.yichede.yichederrpg.accessory.AccessorySpecialEffectHandler;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.equipment.AffixType;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.core.EventModule;
import com.yichede.yichederrpg.equipment.affix.*;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.attribute.AttributeAPIImpl;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.Set;

public class EquipmentModule extends EventModule {
    
    public static final String MODULE_ID = "equipment";
    
    private EquipmentAPIImpl api;
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"attributes"};
    }

    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("載入裝備系統...");
        
        api = new EquipmentAPIImpl();
        
        // 註冊預設詞綴
        registerDefaultAffixes();
        
        // 註冊事件處理器
        registerHandler(new EquipmentEventHandler(api));
        var attrApi = RPGSystemAPI.getAttributeAPI()
                .filter(AttributeAPIImpl.class::isInstance)
                .map(AttributeAPIImpl.class::cast)
                .orElseThrow(() -> new IllegalStateException("equipment 需要 AttributeAPIImpl"));
        registerHandler(new EquipmentAttributeApplier(api, attrApi));
        registerHandler(new EquipmentSetEffectHandler(attrApi));
        registerHandler(new AccessoryAttributeApplier(attrApi));
        registerHandler(new AccessorySpecialEffectHandler(attrApi));
        registerHandler(new EquipmentAffixEffectHandler(api));
        registerHandler(new RiftGuardianWeaponEffectHandler());
        registerHandler(new WorldBossEquipmentEffectHandler());
        registerHandler(new RiftHunterBowEffectHandler());
        registerHandler(new BowDrawSpeedEventHandler());
        registerHandler(new AxeCombatIdentityHandler(api));
        registerHandler(new RefineMilestoneEffectHandler(api));

        // 註冊武器欄位事件處理器
        YiCheDeRPG.LOGGER.info("裝備系統載入完成！已註冊 {} 個詞綴", api.getAllAffixes().size());
    }
    
    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(IEquipmentAPI.class, api);
    }
    
    private void registerDefaultAffixes() {
        // ==================== 前綴詞綴 ====================
        
        // 武器前綴
        api.registerAffix(new StatAffix(
                "sharp", "鋒利的", AffixType.PREFIX,
                Rarity.COMMON, Set.of(EquipmentType.SWORD, EquipmentType.AXE),
                100, "physical_attack", 2, 10, false
        ));
        
        api.registerAffix(new StatAffix(
                "mighty", "強力的", AffixType.PREFIX,
                Rarity.UNCOMMON, Set.of(EquipmentType.SWORD, EquipmentType.AXE),
                80, "physical_attack", 8, 20, false
        ));
        
        api.registerAffix(new StatAffix(
                "devastating", "毀滅的", AffixType.PREFIX,
                Rarity.RARE, Set.of(EquipmentType.SWORD, EquipmentType.AXE),
                50, "physical_attack", 15, 35, false
        ));
        
        api.registerAffix(new StatAffix(
                "arcane", "奧術的", AffixType.PREFIX,
                Rarity.COMMON, Set.of(EquipmentType.SWORD),
                80, "magic_attack", 3, 12, false
        ));

        // 吸血類（數值為百分比，採用加法，數值刻意偏低以平衡）
        api.registerAffix(new StatAffix(
                "lifesteal_physical", "嗜血的", AffixType.SUFFIX,
                Rarity.RARE, Set.of(
                        EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.MACE,
                        EquipmentType.MELEE, EquipmentType.BOW, EquipmentType.CROSSBOW, EquipmentType.TRIDENT),
                60, AttributeTypes.PHYSICAL_LIFESTEAL, 1, 3, false
        ));
        api.registerAffix(new StatAffix(
                "lifesteal_magic", "汲能的", AffixType.SUFFIX,
                Rarity.RARE, Set.of(
                        EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.MACE,
                        EquipmentType.MELEE, EquipmentType.BOW, EquipmentType.CROSSBOW, EquipmentType.TRIDENT, EquipmentType.OTHER),
                55, AttributeTypes.MAGIC_LIFESTEAL, 1, 3, false
        ));
        api.registerAffix(new StatAffix(
                "lifesteal_global", "貪婪的", AffixType.SUFFIX,
                Rarity.EPIC, Set.of(
                        EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.MACE,
                        EquipmentType.MELEE, EquipmentType.BOW, EquipmentType.CROSSBOW, EquipmentType.TRIDENT, EquipmentType.OTHER),
                40, AttributeTypes.GLOBAL_LIFESTEAL, 2, 5, false
        ));

        // 冷卻縮減：所有裝備皆可出，數值低、稀有度低，偏向平衡
        api.registerAffix(new StatAffix(
                "cdr_minor", "靈巧的", AffixType.SUFFIX,
                Rarity.UNCOMMON, Set.of(EquipmentType.OTHER, EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.MACE,
                        EquipmentType.MELEE, EquipmentType.BOW, EquipmentType.CROSSBOW, EquipmentType.TRIDENT,
                        EquipmentType.HELMET, EquipmentType.CHESTPLATE, EquipmentType.LEGGINGS, EquipmentType.BOOTS),
                85, AttributeTypes.COOLDOWN_REDUCTION, 1, 2.5, false
        ));
        api.registerAffix(new StatAffix(
                "cdr_major", "迅捷的", AffixType.SUFFIX,
                Rarity.RARE, Set.of(EquipmentType.OTHER, EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.MACE,
                        EquipmentType.MELEE, EquipmentType.BOW, EquipmentType.CROSSBOW, EquipmentType.TRIDENT,
                        EquipmentType.HELMET, EquipmentType.CHESTPLATE, EquipmentType.LEGGINGS, EquipmentType.BOOTS),
                65, AttributeTypes.COOLDOWN_REDUCTION, 2, 4, false
        ));
        
        api.registerAffix(new StatAffix(
                "mystic", "神秘的", AffixType.PREFIX,
                Rarity.RARE, Set.of(EquipmentType.SWORD),
                40, "magic_attack", 10, 25, false
        ));
        
        // 盔甲前綴
        api.registerAffix(new StatAffix(
                "sturdy", "堅固的", AffixType.PREFIX,
                Rarity.COMMON, Set.of(EquipmentType.HELMET, EquipmentType.CHESTPLATE, EquipmentType.LEGGINGS, EquipmentType.BOOTS),
                100, "max_health", 5, 20, false
        ));
        
        api.registerAffix(new StatAffix(
                "fortified", "強化的", AffixType.PREFIX,
                Rarity.UNCOMMON, Set.of(EquipmentType.HELMET, EquipmentType.CHESTPLATE, EquipmentType.LEGGINGS, EquipmentType.BOOTS),
                70, "max_health", 15, 40, false
        ));
        
        api.registerAffix(new StatAffix(
                "titan", "泰坦的", AffixType.PREFIX,
                Rarity.EPIC, Set.of(EquipmentType.HELMET, EquipmentType.CHESTPLATE, EquipmentType.LEGGINGS, EquipmentType.BOOTS),
                30, "max_health", 30, 80, false
        ));
        
        // ==================== 後綴詞綴 ====================
        
        // 通用後綴
        api.registerAffix(new StatAffix(
                "of_strength", "力量之", AffixType.SUFFIX,
                Rarity.COMMON, Set.of(),
                100, "strength", 1, 5, false
        ));
        
        api.registerAffix(new StatAffix(
                "of_agility", "敏捷之", AffixType.SUFFIX,
                Rarity.COMMON, Set.of(),
                100, "agility", 1, 5, false
        ));
        
        api.registerAffix(new StatAffix(
                "of_vitality", "體質之", AffixType.SUFFIX,
                Rarity.COMMON, Set.of(),
                100, "vitality", 1, 5, false
        ));
        
        api.registerAffix(new StatAffix(
                "of_intelligence", "智力之", AffixType.SUFFIX,
                Rarity.COMMON, Set.of(),
                100, "intelligence", 1, 5, false
        ));
        
        api.registerAffix(new StatAffix(
                "of_luck", "幸運之", AffixType.SUFFIX,
                Rarity.COMMON, Set.of(),
                100, "luck", 1, 5, false
        ));
        
        // 高級後綴
        api.registerAffix(new StatAffix(
                "of_the_warrior", "戰士之", AffixType.SUFFIX,
                Rarity.RARE, Set.of(),
                40, "strength", 5, 15, false
        ));
        
        api.registerAffix(new StatAffix(
                "of_the_assassin", "刺客之", AffixType.SUFFIX,
                Rarity.RARE, Set.of(),
                40, "agility", 5, 15, false
        ));
        
        api.registerAffix(new StatAffix(
                "of_the_guardian", "守護者之", AffixType.SUFFIX,
                Rarity.RARE, Set.of(),
                40, "vitality", 5, 15, false
        ));
        
        api.registerAffix(new StatAffix(
                "of_the_mage", "法師之", AffixType.SUFFIX,
                Rarity.RARE, Set.of(),
                40, "intelligence", 5, 15, false
        ));
        
        // 暴擊相關
        api.registerAffix(new StatAffix(
                "of_precision", "精準之", AffixType.SUFFIX,
                Rarity.UNCOMMON, Set.of(EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.BOW),
                60, "crit_rate", 0.02, 0.08, true
        ));
        
        api.registerAffix(new StatAffix(
                "of_devastation", "致命之", AffixType.SUFFIX,
                Rarity.RARE, Set.of(EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.BOW),
                30, "crit_damage", 0.1, 0.3, true
        ));

        api.registerAffix(new StatAffix(
                "quick_draw", "迅弦的", AffixType.SUFFIX,
                Rarity.RARE, Set.of(EquipmentType.BOW),
                45, AttributeTypes.BOW_DRAW_SPEED, 8, 18, false
        ));

        api.registerAffix(new StatAffix(
                "storm_draw", "暴風拉弦", AffixType.PREFIX,
                Rarity.LEGENDARY, Set.of(EquipmentType.BOW),
                25, AttributeTypes.BOW_DRAW_SPEED, 18, 32, false
        ));
        
        // 閃避相關
        api.registerAffix(new StatAffix(
                "of_evasion", "閃避之", AffixType.SUFFIX,
                Rarity.UNCOMMON, Set.of(EquipmentType.HELMET, EquipmentType.CHESTPLATE, EquipmentType.LEGGINGS, EquipmentType.BOOTS),
                50, "evasion_rate", 0.01, 0.05, true
        ));
        
        // ==================== 高階防禦詞綴 ====================
        api.registerAffix(new StatAffix(
                "fortified_body", "堅韌的", AffixType.PREFIX,
                Rarity.RARE, Set.of(EquipmentType.ARMOR),
                60, AttributeTypes.PHYSICAL_REDUCTION, 0.03, 0.07, true
        ));

        // ==================== 效果詞綴 ====================
        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "blood_drain"), Component.translatable("affix.yichederrpg.blood_drain"), AffixType.SUFFIX,
                Rarity.RARE, Set.of(EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.TRIDENT, EquipmentType.MELEE),
                35, 20, Rarity.RARE.ordinal(), 0.0,
                0.10, 0.18,
                "tooltip.yichederrpg.affix.blood_drain", value -> value * 100
        ));

        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "storm_strike"), Component.translatable("affix.yichederrpg.storm_strike"), AffixType.PREFIX,
                Rarity.RARE, Set.of(EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.TRIDENT, EquipmentType.MELEE),
                25, 25, Rarity.EPIC.ordinal(), 0.0,
                0.22, 0.35,
                "tooltip.yichederrpg.affix.storm_strike", value -> value * 100
        ));

        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "soothing_guard"), Component.translatable("affix.yichederrpg.soothing_guard"), AffixType.SUFFIX,
                Rarity.RARE, Set.of(EquipmentType.ARMOR),
                30, 15, 1, 0.0,
                0.18, 0.28,
                "tooltip.yichederrpg.affix.soothing_guard", value -> value * 100
        ));

        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "bow_volley"), Component.translatable("affix.yichederrpg.bow_volley"), AffixType.SUFFIX,
                Rarity.RARE, Set.of(EquipmentType.BOW),
                30, 20, 2, 0.0,
                0.20, 0.35,
                "tooltip.yichederrpg.affix.bow_volley", value -> value * 100
        ));

        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "storm_wrath"), Component.translatable("affix.yichederrpg.storm_wrath"), AffixType.PREFIX,
                Rarity.EPIC, Set.of(EquipmentType.SWORD, EquipmentType.AXE, EquipmentType.TRIDENT, EquipmentType.MELEE),
                20, 30, Rarity.EPIC.ordinal(), 0.0,
                0.35, 0.52,
                "tooltip.yichederrpg.affix.storm_wrath", value -> value * 100
        ));

        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "soothing_guard_plus"), Component.translatable("affix.yichederrpg.soothing_guard_plus"), AffixType.SUFFIX,
                Rarity.EPIC, Set.of(EquipmentType.ARMOR),
                20, 18, Rarity.EPIC.ordinal(), 0.0,
                0.26, 0.38,
                "tooltip.yichederrpg.affix.soothing_guard_plus", value -> value * 100
        ));

        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "bow_hailstorm"), Component.translatable("affix.yichederrpg.bow_hailstorm"), AffixType.SUFFIX,
                Rarity.EPIC, Set.of(EquipmentType.BOW, EquipmentType.CROSSBOW),
                20, 22, Rarity.EPIC.ordinal(), 0.0,
                0.30, 0.48,
                "tooltip.yichederrpg.affix.bow_hailstorm", value -> value * 100
        ));

        api.registerAffix(new EffectAffix(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "arcane_leech"), Component.translatable("affix.yichederrpg.arcane_leech"), AffixType.SUFFIX,
                Rarity.EPIC, Set.of(EquipmentType.RANGED, EquipmentType.OTHER),
                18, 25, Rarity.EPIC.ordinal(), 0.0,
                0.22, 0.38,
                "tooltip.yichederrpg.affix.arcane_leech", value -> value * 100
        ));

        YiCheDeRPG.LOGGER.debug("已註冊 {} 個詞綴", api.getAllAffixes().size());
    }
}
