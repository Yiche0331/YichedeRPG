package com.yichede.yichederrpg.api;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.attribute.IAttributeAPI;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.api.monster.IMonsterAPI;
import com.yichede.yichederrpg.api.quest.IQuestAPI;
import com.yichede.yichederrpg.api.refine.IRefineAPI;
import com.yichede.yichederrpg.api.resource.IResourceAPI;
import com.yichede.yichederrpg.api.skill.ISkillAPI;
import com.yichede.yichederrpg.core.RPGEventBus;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class RPGSystemAPI {
    
    private static final Map<Class<?>, Object> API_REGISTRY = new ConcurrentHashMap<>();
    private static volatile boolean loaded;
    
    private RPGSystemAPI() {}
    
    public static void registerAPI(Class<?> apiClass, Object instance) {
        registerAPIs(Map.of(apiClass, instance));
    }

    /** Validate the whole module before publishing any of its APIs. */
    public static synchronized void registerAPIs(Map<Class<?>, Object> instances) {
        var snapshot = Map.copyOf(instances);
        snapshot.forEach((type, instance) -> {
            if (!type.isInstance(instance)) {
                throw new IllegalArgumentException("API 類型不符: " + type.getName() + " / " + instance.getClass().getName());
            }
            if (API_REGISTRY.containsKey(type)) {
                throw new IllegalStateException("API 重複註冊: " + type.getName());
            }
        });
        API_REGISTRY.putAll(snapshot);
    }

    /** A module must never remove a different provider's registration. */
    public static synchronized void unregisterAPIs(Map<Class<?>, Object> instances) {
        instances.forEach((type, instance) ->
                API_REGISTRY.computeIfPresent(type, (key, current) -> current == instance ? null : current));
    }

    public static <T> Optional<T> getAPI(Class<T> apiClass) {
        return Optional.ofNullable(apiClass.cast(API_REGISTRY.get(apiClass)));
    }
    
    public static Optional<IAttributeAPI> getAttributeAPI() {
        return getAPI(IAttributeAPI.class);
    }
    
    public static Optional<IResourceAPI> getResourceAPI() {
        return getAPI(IResourceAPI.class);
    }
    
    public static Optional<ISkillAPI> getSkillAPI() {
        return getAPI(ISkillAPI.class);
    }
    
    public static Optional<IEquipmentAPI> getEquipmentAPI() {
        return getAPI(IEquipmentAPI.class);
    }
    
    public static Optional<IMonsterAPI> getMonsterAPI() {
        return getAPI(IMonsterAPI.class);
    }
    
    public static Optional<IQuestAPI> getQuestAPI() {
        return getAPI(IQuestAPI.class);
    }
    
    public static Optional<IRefineAPI> getRefineAPI() {
        return getAPI(IRefineAPI.class);
    }
    
    public static RPGEventBus getEventBus() {
        return RPGEventBus.get();
    }
    
    public static boolean isLoaded() {
        return loaded;
    }
    
    public static void setLoaded(boolean value) {
        loaded = value;
    }
    
    public static String getModId() {
        return YiCheDeRPG.MOD_ID;
    }
}
