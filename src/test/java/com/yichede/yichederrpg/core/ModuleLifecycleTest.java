package com.yichede.yichederrpg.core;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Standalone JVM. No game, worlds, client setup, or registry bootstrap. */
public final class ModuleLifecycleTest {
    private static final List<String> calls = new ArrayList<>();

    public static final class Ping extends Event {}

    public static final class Listener {
        int count;
        @SubscribeEvent
        public void onPing(Ping ignored) {
            count++;
        }
    }

    private static class Probe extends EventModule {
        private final String id;
        private final String[] dependencies;
        private final Listener listener = new Listener();
        private Map<Class<?>, Object> apis = Map.of();

        Probe(String id, String... dependencies) {
            this.id = id;
            this.dependencies = dependencies;
        }

        @Override public String getModuleId() { return id; }
        @Override public String[] getDependencies() { return dependencies; }
        @Override public Map<Class<?>, Object> getAPIInstances() { return apis; }

        @Override public void onLoad() {
            calls.add("+" + id);
            registerHandler(listener);
        }

        @Override public void onUnload() {
            calls.add("-" + id);
            super.onUnload();
        }
    }

    public static void main(String[] args) {
        var catalog = new ModuleManager();
        require(catalog.getLoadOrder().equals(List.of("attributes", "resources", "skills", "equipment",
                "firearms", "refine", "life_skills", "monsters", "parties", "quests", "dimensions",
                "dungeons", "workshop", "warships")),
                "built-in order changed");
        require(catalog.getLoadedModuleIds().isEmpty(), "construction is not loading");
        invalidGraphs();
        // Only this isolated verification process owns this bus.
        NeoForge.EVENT_BUS.start();
        loadAndUnload();
        rollback();
        rejectInvalidAPIs();
        System.out.println("Module lifecycle OK: catalog, dependencies, API ownership, listeners, rollback");
    }

    private static void invalidGraphs() {
        var first = new Probe("first");
        var duplicate = new ModuleManager(List.of(first));
        expectFailure(() -> duplicate.registerModule(new Probe("first")), "first");
        require(duplicate.getModules().get("first") == first, "duplicate replaced original");
        expectFailure(() -> new ModuleManager(List.of(first, new Probe("b", "missing"))).loadAllModules(),
                "b -> missing");
        expectFailure(() -> new ModuleManager(List.of(first, new Probe("b", "c"), new Probe("c", "b")))
                .loadAllModules(), "b -> c -> b");
        expectFailure(() -> new ModuleManager(List.of(new Probe("self", "self"))).loadAllModules(),
                "self -> self");
        require(calls.isEmpty() && !RPGSystemAPI.isLoaded(), "invalid graph had side effects");
    }

    private static void loadAndUnload() {
        var provider = new Probe("provider");
        provider.apis = Map.of(Listener.class, provider.listener);
        var client = new Probe("client", "provider") {
            @Override public void onLoad() {
                require(RPGSystemAPI.getAPI(Listener.class).orElseThrow() == provider.listener,
                        "dependency API must be available during load");
                require(!RPGSystemAPI.isLoaded(), "reported ready too early");
                super.onLoad();
            }
        };
        var modules = new ModuleManager(List.of(client, provider, new Probe("extra", "provider")));
        var order = List.of("provider", "client", "extra");
        require(modules.getLoadOrder().equals(order), "dependency order");
        require(modules.getModule("client").isEmpty(), "registration exposed inactive module");
        for (int pass = 1; pass <= 2; pass++) {
            calls.clear();
            modules.loadAllModules();
            modules.loadAllModules();
            expectFailure(() -> modules.registerModule(new Probe("late")), "READY");
            require(modules.getLoadedModuleIds().equals(order) && RPGSystemAPI.isLoaded(), "loaded IDs");
            require(modules.getModule("client").orElseThrow() == client, "active instance");
            NeoForge.EVENT_BUS.post(new Ping());
            require(provider.listener.count == pass, "listener absent or registered twice");
            modules.unloadAllModules();
            modules.unloadAllModules();
            require(calls.equals(List.of("+provider", "+client", "+extra", "-extra", "-client", "-provider")),
                    "load and reverse unload exactly once");
            NeoForge.EVENT_BUS.post(new Ping());
            require(provider.listener.count == pass, "listener still registered after unload");
            require(!modules.isModuleLoaded("provider") && !RPGSystemAPI.isLoaded(), "still ready after unload");
            require(RPGSystemAPI.getAPI(Listener.class).isEmpty(), "stale API after unload");
        }
    }

    private static void rollback() {
        calls.clear();
        var base = new Probe("base");
        base.apis = Map.of(Listener.class, base.listener);
        Probe broken = new Probe("broken", "base") {
            @Override public void onLoad() {
                super.onLoad();
                throw new IllegalStateException("load error");
            }

            @Override public void onUnload() {
                super.onUnload();
                throw new IllegalStateException("cleanup error");
            }
        };
        var modules = new ModuleManager(List.of(base, broken, new Probe("dependent", "broken")));
        var failure = expectFailure(modules::loadAllModules, "broken");
        require(failure.getCause().getMessage().equals("load error"), "lost root failure");
        require(failure.getSuppressed().length == 1, "lost cleanup error");
        require(calls.equals(List.of("+base", "+broken", "-broken", "-base")), "rollback sequence");
        require(modules.getLoadedModuleIds().isEmpty() && !RPGSystemAPI.isLoaded(), "partial success");
        require(RPGSystemAPI.getAPI(Listener.class).isEmpty(), "leaked API");
        NeoForge.EVENT_BUS.post(new Ping());
        require(broken.listener.count == 0 && base.listener.count == 0, "leaked listeners");
    }

    private static void rejectInvalidAPIs() {
        var existing = new Listener();
        RPGSystemAPI.registerAPI(Listener.class, existing);
        try {
            var duplicate = new Probe("duplicate");
            duplicate.apis = Map.of(Listener.class, duplicate.listener, CharSequence.class, "partial");
            expectFailure(() -> new ModuleManager(List.of(duplicate)).loadAllModules(), "duplicate");
            require(RPGSystemAPI.getAPI(Listener.class).orElseThrow() == existing, "replaced external API");
            require(RPGSystemAPI.getAPI(CharSequence.class).isEmpty(), "published part of rejected batch");
            expectFailure(() -> RPGSystemAPI.registerAPI(CharSequence.class, 42), "CharSequence");
            require(RPGSystemAPI.getAPI(CharSequence.class).isEmpty(), "registered invalid API");
        } finally {
            RPGSystemAPI.unregisterAPIs(Map.of(Listener.class, existing));
        }
    }

    private static RuntimeException expectFailure(Runnable action, String detail) {
        try {
            action.run();
        } catch (IllegalStateException | IllegalArgumentException failure) {
            require(failure.getMessage().contains(detail), "missing " + detail + " in " + failure);
            return failure;
        }
        throw new AssertionError("expected failure: " + detail);
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
