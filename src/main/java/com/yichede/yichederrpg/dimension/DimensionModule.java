package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.core.EventModule;

public final class DimensionModule extends EventModule {
    
    public static final String MODULE_ID = "dimensions";
    
    @Override
    public String getModuleId() {
        return MODULE_ID;
    }
    
    @Override
    public void onLoad() {
        registerHandler(DimensionEventHandler.class);
    }
}
