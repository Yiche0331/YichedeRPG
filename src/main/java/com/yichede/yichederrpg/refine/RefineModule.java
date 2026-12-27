package com.yichede.yichederrpg.refine;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.refine.IRefineAPI;
import com.yichede.yichederrpg.core.IRPGModule;

import java.util.Map;

public class RefineModule implements IRPGModule {
    
    public static final String MODULE_ID = "refine";
    
    private RefineAPIImpl api;
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("載入精煉系統...");
        
        api = new RefineAPIImpl();
        
        YiCheDeRPG.LOGGER.info("精煉系統載入完成！");
    }
    
    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(IRefineAPI.class, api);
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"equipment"};
    }
}

