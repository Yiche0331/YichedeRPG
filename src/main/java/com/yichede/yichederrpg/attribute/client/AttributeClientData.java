package com.yichede.yichederrpg.attribute.client;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class AttributeClientData {
    
private static final Map<String, Double> ATTRIBUTES = new HashMap<>();
private static final Map<String, Double> BASE_ATTRIBUTES = new HashMap<>();
    private static int availablePoints = 0;
    private static String playerClassId = "";
    
    private AttributeClientData() {}
    
    public static void update(Map<String, Double> newValues, Map<String, Double> newBaseValues, int points, String classId) {
        ATTRIBUTES.clear();
        ATTRIBUTES.putAll(newValues);
        BASE_ATTRIBUTES.clear();
        BASE_ATTRIBUTES.putAll(newBaseValues);
        availablePoints = points;
        playerClassId = classId == null ? "" : classId;
    }
    
    public static Map<String, Double> getAttributes() {
        return Collections.unmodifiableMap(ATTRIBUTES);
    }
    
    public static double get(String id) {
        return ATTRIBUTES.getOrDefault(id, 0.0);
    }
    
    public static double getBase(String id) {
        return BASE_ATTRIBUTES.getOrDefault(id, 0.0);
    }
    
    public static int getAvailablePoints() {
        return availablePoints;
    }

    public static String getPlayerClassId() {
        return playerClassId;
    }
}


