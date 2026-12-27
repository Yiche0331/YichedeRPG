package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.monster.IMonsterAPI;
import com.yichede.yichederrpg.core.EventModule;
import com.yichede.yichederrpg.equipment.MonsterAffixEffectHandler;

import java.util.Map;

public class MonsterModule extends EventModule {
    
    public static final String MODULE_ID = "monsters";
    
    private MonsterAPIImpl api;
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"attributes", "equipment"};
    }

    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("載入怪物系統...");

        api = new MonsterAPIImpl();

        // 註冊特殊能力
        registerSpecialAbilities();

        // 註冊事件處理器
        registerHandler(new MonsterEventHandler(api));
        registerHandler(new MonsterDefenseHandler(api));
        registerHandler(new MonsterDamageTracker(api));
        registerHandler(new PesticideFrenzyHandler());
        registerHandler(new MonsterAffixEffectHandler());

        YiCheDeRPG.LOGGER.info("怪物系統載入完成！");
    }

    private void registerSpecialAbilities() {
        // 註冊預設特殊能力
        api.registerSpecialAbility(new com.yichede.yichederrpg.monster.abilities.FireAuraAbility());
        api.registerSpecialAbility(new com.yichede.yichederrpg.monster.abilities.IceAuraAbility());
        api.registerSpecialAbility(new com.yichede.yichederrpg.monster.abilities.RegenerationAbility());
        api.registerSpecialAbility(new com.yichede.yichederrpg.monster.abilities.SummonMinionsAbility());
        // 隱形能力已關閉 - 不喜歡隱形

        YiCheDeRPG.LOGGER.debug("已註冊 {} 個特殊能力", api.getAllSpecialAbilities().size());
    }

    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(IMonsterAPI.class, api);
    }
}

