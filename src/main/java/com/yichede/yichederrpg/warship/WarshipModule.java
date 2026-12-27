package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.api.RemoteMenuAccess;
import com.yichede.yichederrpg.core.EventModule;
import com.yichede.yichederrpg.warship.network.WarshipNetworking;
import net.neoforged.bus.api.IEventBus;

import java.util.Map;

/** Ship registries and payloads must exist before the gameplay modules start. */
public final class WarshipModule extends EventModule {
    public static final String MODULE_ID = "warships";
    private WarshipRemoteMenuSession menus;

    public static void registerNetworking(IEventBus modBus) {
        modBus.register(WarshipNetworking.class);
    }

    @Override public String getModuleId() { return MODULE_ID; }

    @Override public String[] getDependencies() {
        return new String[]{"parties", "dimensions", "workshop"};
    }

    @Override public void onLoad() {
        menus = new WarshipRemoteMenuSession();
        registerHandler(new WarshipEvents(menus));
    }

    @Override public Map<Class<?>, Object> getAPIInstances() {
        return menus == null ? Map.of() : Map.of(RemoteMenuAccess.class, menus);
    }

    @Override public void onUnload() {
        try {
            super.onUnload();
        } finally {
            // No server or world during startup rollback. Chunk leases belong to server events.
            if (menus != null) menus.clear();
            menus = null;
        }
    }
}
