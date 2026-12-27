package com.yichede.yichederrpg.core;

import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

/** Tracks only manual game-bus registrations, never @EventBusSubscriber classes. */
public abstract class EventModule implements IRPGModule {
    private final List<Object> listeners = new ArrayList<>();

    protected final void registerHandler(Object handler) {
        // Keep the instance even if registration fails part-way through its methods.
        listeners.add(handler);
        NeoForge.EVENT_BUS.register(handler);
    }

    @Override
    public void onUnload() {
        IllegalStateException failure = null;
        for (Object handler : listeners.reversed()) {
            try {
                NeoForge.EVENT_BUS.unregister(handler);
            } catch (RuntimeException | LinkageError cause) {
                if (failure == null) failure = new IllegalStateException("無法解除事件註冊: " + getModuleId());
                failure.addSuppressed(cause);
            }
        }
        listeners.clear();
        if (failure != null) throw failure;
    }
}
