package com.yichede.yichederrpg.api.resource;

import net.minecraft.world.entity.player.Player;

public interface IResourceAPI {
    
    // ==================== 生命值 ====================
    
    double getCurrentHealth(Player player);
    
    double getMaxHealth(Player player);
    
    void setCurrentHealth(Player player, double value);
    
    void heal(Player player, double amount);
    
    // ==================== 魔力值 ====================
    
    double getCurrentMana(Player player);
    
    double getMaxMana(Player player);
    
    void setCurrentMana(Player player, double value);
    
    boolean consumeMana(Player player, double amount);
    
    void restoreMana(Player player, double amount);
    
    boolean hasMana(Player player, double amount);
    
    // ==================== 體力值 ====================
    
    double getCurrentStamina(Player player);
    
    double getMaxStamina(Player player);
    
    void setCurrentStamina(Player player, double value);
    
    boolean consumeStamina(Player player, double amount);
    
    void restoreStamina(Player player, double amount);
    
    boolean hasStamina(Player player, double amount);
    
    // ==================== 回復相關 ====================
    
    double getHealthRegenRate(Player player);
    
    double getManaRegenRate(Player player);
    
    double getStaminaRegenRate(Player player);
    
    boolean isIdle(Player player);
}

