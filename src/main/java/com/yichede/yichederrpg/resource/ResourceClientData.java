package com.yichede.yichederrpg.resource;

public final class ResourceClientData {
    
    private static double currentMana = 0;
    private static double maxMana = 0;
    private static double currentStamina = 0;
    private static double maxStamina = 0;
    
    private ResourceClientData() {}
    
    public static void update(double currentMana, double maxMana, double currentStamina, double maxStamina) {
        ResourceClientData.currentMana = currentMana;
        ResourceClientData.maxMana = maxMana;
        ResourceClientData.currentStamina = currentStamina;
        ResourceClientData.maxStamina = maxStamina;
    }
    
    public static double getCurrentMana() {
        return currentMana;
    }
    
    public static double getMaxMana() {
        return maxMana;
    }
    
    public static double getCurrentStamina() {
        return currentStamina;
    }
    
    public static double getMaxStamina() {
        return maxStamina;
    }
}








