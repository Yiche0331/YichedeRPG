package com.yichede.yichederrpg.core;

import java.util.Collections;
import java.util.Map;

/** One required, in-process gameplay module; not a separate NeoForge mod. */
public interface IRPGModule {
    
    String getModuleId();
    
    /** Called after all dependencies and their APIs are available. */
    void onLoad();
    
    /** Release owned listeners/state, even after a partially completed onLoad. */
    default void onUnload() {}
    
    /** The manager publishes these APIs after onLoad and withdraws them on unload. */
    default Map<Class<?>, Object> getAPIInstances() {
        return Collections.emptyMap();
    }
    
    /** Stable module IDs. This must be side-effect free, including before onLoad. */
    default String[] getDependencies() {
        return new String[0];
    }
}

