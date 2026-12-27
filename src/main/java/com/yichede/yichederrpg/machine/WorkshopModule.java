package com.yichede.yichederrpg.machine;

import com.yichede.yichederrpg.core.EventModule;
import com.yichede.yichederrpg.spiritpool.SpiritPoolProtectionHandler;
import com.yichede.yichederrpg.spiritvein.SpiritVeinNodeProtectionHandler;
import com.yichede.yichederrpg.spiritvein.SpiritVeinVillageScanner;
import com.yichede.yichederrpg.storage.CondensedChestUpgradeHandler;

import java.util.Map;

/** Runtime services only. Block, menu and capability registration stays in the mod bootstrap. */
public final class WorkshopModule extends EventModule {
    public static final String MODULE_ID = "workshop";
    private SpiritFluidPipeNetworkManager pipes;
    private Map<Class<?>, Object> services = Map.of();

    @Override public String getModuleId() { return MODULE_ID; }

    @Override
    public String[] getDependencies() {
        // Tempering equipment, repair commissions and the hub's shared energy supply.
        return new String[]{"equipment", "quests", "dimensions"};
    }

    @Override
    public void onLoad() {
        pipes = new SpiritFluidPipeNetworkManager();
        registerHandler(pipes);
        registerHandler(SpiritPoolProtectionHandler.class);
        registerHandler(SpiritVeinNodeProtectionHandler.class);
        registerHandler(new SpiritVeinVillageScanner());
        registerHandler(CondensedChestUpgradeHandler.class);
        services = Map.of(PipeNetworkAPI.class, pipes, WorkshopEnergy.class, new HubWorkshopEnergy());
    }

    @Override
    public Map<Class<?>, Object> getAPIInstances() {
        return services;
    }

    @Override
    public void onUnload() {
        try {
            super.onUnload();
        } finally {
            if (pipes != null) pipes.clear();
            pipes = null;
            services = Map.of();
        }
    }
}
