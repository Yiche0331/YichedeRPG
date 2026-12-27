package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.core.IRPGModule;
import net.neoforged.neoforge.common.NeoForge;

public class DimensionModule implements IRPGModule {
    
    public static final String MODULE_ID = "dimensions";
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public void onLoad() {
        YiCheDeRPG.LOGGER.info("載入維度系統...");
        
        // 註冊事件處理器 - 使用 Class 而不是 instance，因為方法是靜態的
        // DimensionEventHandler 已經透過 @EventBusSubscriber 自動註冊，這裡不需要手動註冊
        
        YiCheDeRPG.LOGGER.info("維度系統載入完成！");
    }
}
