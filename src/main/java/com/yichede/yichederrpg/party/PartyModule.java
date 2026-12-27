package com.yichede.yichederrpg.party;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.core.IRPGModule;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Map;

public class PartyModule implements IRPGModule {

    public static final String MODULE_ID = "parties";

    private PartyAPI api;
    private PartyEventHandler handler;

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    @Override
    public void onLoad() {
        if (handler != null) return;
        YiCheDeRPG.LOGGER.info("載入隊伍系統...");
        api = new PartyAPI();
        handler = new PartyEventHandler();
        NeoForge.EVENT_BUS.register(handler);
        YiCheDeRPG.LOGGER.info("隊伍系統載入完成！");
    }

    @Override
    public void onUnload() {
        if (handler != null) NeoForge.EVENT_BUS.unregister(handler);
        handler = null;
        PartyService.clearSession();
    }

    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(PartyAPI.class, api);
    }
}

