package com.yichede.yichederrpg.resource;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.resource.IResourceAPI;
import com.yichede.yichederrpg.core.EventModule;

import java.util.Map;

public class ResourceModule extends EventModule {
    
    public static final String MODULE_ID = "resources";
    
    private ResourceAPIImpl api;
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("載入資源系統...");
        
        api = new ResourceAPIImpl();
        
        // 註冊事件處理器
        registerHandler(new ResourceEventHandler(api));
        registerHandler(new VoidLethalityHandler());
        
        YiCheDeRPG.LOGGER.info("資源系統載入完成！");
    }
    
    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return Map.of(IResourceAPI.class, api);
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"attributes"};
    }
}

