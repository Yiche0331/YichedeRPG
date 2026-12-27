package com.yichede.yichederrpg.core;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeModule;
import com.yichede.yichederrpg.dimension.DimensionModule;
import com.yichede.yichederrpg.dungeon.DungeonModule;
import com.yichede.yichederrpg.equipment.EquipmentModule;
import com.yichede.yichederrpg.firearm.FirearmModule;
import com.yichede.yichederrpg.machine.WorkshopModule;
import com.yichede.yichederrpg.monster.MonsterModule;
import com.yichede.yichederrpg.party.PartyModule;
import com.yichede.yichederrpg.quest.QuestModule;
import com.yichede.yichederrpg.refine.RefineModule;
import com.yichede.yichederrpg.resource.ResourceModule;
import com.yichede.yichederrpg.skill.SkillModule;
import com.yichede.yichederrpg.warship.WarshipModule;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Owns the required modules for the lifetime of the mod, not for each world. */
public class ModuleManager {
    private enum Phase { IDLE, LOADING, READY, UNLOADING, FAILED }

    private final Map<String, IRPGModule> modules = new LinkedHashMap<>();
    private final LinkedHashMap<String, Map<Class<?>, Object>> loaded = new LinkedHashMap<>();
    private Phase phase = Phase.IDLE;

    public ModuleManager() {
        this(List.of(
                new AttributeModule(),
                new ResourceModule(),
                new SkillModule(),
                new EquipmentModule(),
                new FirearmModule(),
                new RefineModule(),
                new com.yichede.yichederrpg.lifeskill.LifeSkillModule(),
                new MonsterModule(),
                new PartyModule(),
                new QuestModule(),
                new DimensionModule(),
                new DungeonModule(),
                new WorkshopModule(),
                new WarshipModule()));
    }

    ModuleManager(List<? extends IRPGModule> initialModules) {
        initialModules.forEach(this::registerModule);
    }

    public synchronized void registerModule(IRPGModule module) {
        requirePhase(Phase.IDLE);
        String id = module.getModuleId();
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("模組 ID 不可為空");
        }
        if (modules.putIfAbsent(id, module) != null) {
            throw new IllegalArgumentException("模組 ID 重複: " + id);
        }
    }

    /** Visit dependencies in declaration order; retain the original order for a valid catalog. */
    public synchronized List<String> getLoadOrder() {
        var ordered = new LinkedHashSet<String>();
        var path = new LinkedHashSet<String>();
        for (String id : modules.keySet()) {
            visit(id, path, ordered);
        }
        return List.copyOf(ordered);
    }

    private void visit(String id, Set<String> path, Set<String> ordered) {
        if (ordered.contains(id)) return;
        if (!path.add(id)) {
            throw new IllegalStateException("模組循環相依: " + String.join(" -> ", path) + " -> " + id);
        }
        IRPGModule module = modules.get(id);
        if (module == null) {
            throw new IllegalStateException("缺少必要模組: " + String.join(" -> ", path));
        }
        for (String dependency : module.getDependencies()) {
            visit(dependency, path, ordered);
        }
        path.remove(id);
        ordered.add(id);
    }

    public synchronized void loadAllModules() {
        if (phase == Phase.READY) return;
        requirePhase(Phase.IDLE);
        var order = getLoadOrder(); // Reject invalid graphs before touching any event bus or API.
        if (RPGSystemAPI.isLoaded()) {
            throw new IllegalStateException("已有 RPG 模組管理器完成載入");
        }
        YiCheDeRPG.LOGGER.info("RPG 模組載入順序: {}", order);
        phase = Phase.LOADING;
        for (String id : order) {
            IRPGModule module = modules.get(id);
            long started = System.nanoTime();
            try {
                module.onLoad();
                var apis = Map.copyOf(module.getAPIInstances());
                RPGSystemAPI.registerAPIs(apis);
                loaded.put(id, apis);
            } catch (RuntimeException | LinkageError cause) {
                var failure = new IllegalStateException("模組載入失敗: " + id + " (" + elapsedMillis(started) + " ms)", cause);
                phase = Phase.UNLOADING;
                // A failed onLoad may already own listeners but never counts as loaded.
                unload(id, failure);
                unloadLoaded(failure);
                phase = Phase.FAILED;
                throw failure;
            }
            YiCheDeRPG.LOGGER.info("RPG 模組 {} 載入完成，耗時 {} ms", id, elapsedMillis(started));
        }
        phase = Phase.READY;
        RPGSystemAPI.setLoaded(true);
        YiCheDeRPG.LOGGER.info("已載入 {} 個 RPG 模組: {}", loaded.size(), loaded.keySet());
    }

    private static double elapsedMillis(long started) {
        return (System.nanoTime() - started) / 1_000_000.0;
    }

    public synchronized void unloadAllModules() {
        if (phase == Phase.IDLE || phase == Phase.FAILED) return;
        requirePhase(Phase.READY);
        phase = Phase.UNLOADING;
        RPGSystemAPI.setLoaded(false);
        var failure = new IllegalStateException("RPG 模組卸載失敗");
        unloadLoaded(failure);
        if (failure.getSuppressed().length > 0) {
            phase = Phase.FAILED;
            throw failure;
        }
        phase = Phase.IDLE;
    }

    private void unloadLoaded(IllegalStateException failure) {
        for (String id : getLoadedModuleIds().reversed()) {
            unload(id, failure);
        }
    }

    private void unload(String id, IllegalStateException failure) {
        try {
            modules.get(id).onUnload();
        } catch (RuntimeException | LinkageError cause) {
            failure.addSuppressed(new IllegalStateException("模組卸載失敗: " + id, cause));
        } finally {
            var apis = loaded.remove(id);
            if (apis != null) RPGSystemAPI.unregisterAPIs(apis);
        }
    }

    private void requirePhase(Phase expected) {
        if (phase != expected) {
            throw new IllegalStateException("模組管理器狀態為 " + phase + "，此操作需要 " + expected);
        }
    }

    @SuppressWarnings("unchecked")
    public synchronized <T extends IRPGModule> Optional<T> getModule(String moduleId) {
        return isModuleLoaded(moduleId) ? Optional.of((T) modules.get(moduleId)) : Optional.empty();
    }

    public synchronized boolean isModuleLoaded(String moduleId) {
        return loaded.containsKey(moduleId);
    }

    public synchronized List<String> getLoadedModuleIds() {
        return List.copyOf(loaded.keySet());
    }

    /** All registered modules, including those not yet loaded. */
    public synchronized Map<String, IRPGModule> getModules() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(modules));
    }
}
