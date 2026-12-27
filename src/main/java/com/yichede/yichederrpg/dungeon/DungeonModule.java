package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.core.EventModule;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;

import java.util.Map;

/** The game-bus lifetime belongs to the mod; each server still owns its own sessions. */
public final class DungeonModule extends EventModule {
    public static final String MODULE_ID = "dungeons";
    private DungeonAPI api;

    /** FML needs the spec at construction time, before common setup. */
    public static void registerConfig(ModContainer container) {
        container.registerConfig(ModConfig.Type.LOCAL, DungeonConfig.SPEC, "yichederrpg-dungeons.toml");
    }

    @Override
    public String getModuleId() {
        return MODULE_ID;
    }

    @Override
    public String[] getDependencies() {
        return new String[]{"dimensions", "parties", "monsters", "quests"};
    }

    @Override
    public void onLoad() {
        api = new DungeonAPI();
        // Both interaction listeners use HIGHEST: enforce membership before processing objectives.
        registerHandler(DungeonSessionEvents.class);
        registerHandler(DungeonEventHandler.class);
        registerHandler(DungeonMiningLootHandler.class);
        registerHandler(LootChestInteractionHandler.class);
        registerHandler(RiftGuardianCombatRules.class);
    }

    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return api == null ? Map.of() : Map.of(DungeonAPI.class, api);
    }

    @Override
    public void onUnload() {
        try {
            super.onUnload();
        } finally {
            api = null;
            DungeonManager.clearRuntime();
            DungeonEventHandler.clearTransientState();
        }
    }
}
