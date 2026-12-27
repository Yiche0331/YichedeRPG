package com.yichede.yichederrpg.lifeskill;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.core.IRPGModule;
import net.neoforged.neoforge.common.NeoForge;

public class LifeSkillModule implements IRPGModule {

    public static final String MODULE_ID = "life_skills";

    private LifeSkillEventHandler eventHandler;

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    @Override
    public void onLoad() {
        if (eventHandler != null) return;
        YiCheDeRPG.LOGGER.info("[Life Skill] Registering life skill events");
        eventHandler = new LifeSkillEventHandler();
        NeoForge.EVENT_BUS.register(eventHandler);
    }

    @Override
    public void onUnload() {
        if (eventHandler == null) return;
        NeoForge.EVENT_BUS.unregister(eventHandler);
        eventHandler.clearTransientState();
        eventHandler = null;
    }
}
