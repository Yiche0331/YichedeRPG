package com.yichede.yichederrpg.resource;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.attribute.IAttributeAPI;
import com.yichede.yichederrpg.api.resource.IResourceAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.world.entity.player.Player;

public class ResourceAPIImpl implements IResourceAPI {
    
    private static final long IDLE_THRESHOLD_TICKS = 40; // 2 秒
    
    // ==================== 生命值 ====================
    
    @Override
    public double getCurrentHealth(Player player) {
        return player.getHealth();
    }
    
    @Override
    public double getMaxHealth(Player player) {
        double attrMax = RPGSystemAPI.getAttributeAPI()
                .map(api -> api.getAttribute(player, AttributeTypes.MAX_HEALTH))
                .orElse(20.0);
        var vanilla = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        double vanillaMax = vanilla != null ? vanilla.getValue() : 20.0;
        return Math.max(attrMax, vanillaMax);
    }
    
    @Override
    public void setCurrentHealth(Player player, double value) {
        player.setHealth((float) Math.min(value, getMaxHealth(player)));
    }
    
    @Override
    public void heal(Player player, double amount) {
        if (VoidLethalityHandler.shouldBlockHealing(player)) {
            return;
        }
        RpgDamageBridge.heal(player, amount);
    }
    
    // ==================== 魔力值 ====================
    
    @Override
    public double getCurrentMana(Player player) {
        if (hasClientResourceSnapshot(player, ResourceClientData.getMaxMana())) {
            return ResourceClientData.getCurrentMana();
        }
        return getContainer(player).getCurrentMana();
    }
    
    @Override
    public double getMaxMana(Player player) {
        if (hasClientResourceSnapshot(player, ResourceClientData.getMaxMana())) {
            return ResourceClientData.getMaxMana();
        }
        return RPGSystemAPI.getAttributeAPI()
                .map(api -> api.getAttribute(player, AttributeTypes.MAX_MANA))
                .orElse(50.0);
    }
    
    @Override
    public void setCurrentMana(Player player, double value) {
        ResourceContainer container = getContainer(player);
        container.setCurrentMana(value);
        container.clampMana(getMaxMana(player));
    }
    
    @Override
    public boolean consumeMana(Player player, double amount) {
        return getContainer(player).consumeMana(amount);
    }
    
    @Override
    public void restoreMana(Player player, double amount) {
        ResourceContainer container = getContainer(player);
        container.addMana(amount);
        container.clampMana(getMaxMana(player));
    }
    
    @Override
    public boolean hasMana(Player player, double amount) {
        return getCurrentMana(player) >= amount;
    }
    
    // ==================== 體力值 ====================
    
    @Override
    public double getCurrentStamina(Player player) {
        if (hasClientResourceSnapshot(player, ResourceClientData.getMaxStamina())) {
            return ResourceClientData.getCurrentStamina();
        }
        return getContainer(player).getCurrentStamina();
    }
    
    @Override
    public double getMaxStamina(Player player) {
        if (hasClientResourceSnapshot(player, ResourceClientData.getMaxStamina())) {
            return ResourceClientData.getMaxStamina();
        }
        return RPGSystemAPI.getAttributeAPI()
                .map(api -> api.getAttribute(player, AttributeTypes.MAX_STAMINA))
                .orElse(50.0);
    }
    
    @Override
    public void setCurrentStamina(Player player, double value) {
        ResourceContainer container = getContainer(player);
        container.setCurrentStamina(value);
        container.clampStamina(getMaxStamina(player));
    }
    
    @Override
    public boolean consumeStamina(Player player, double amount) {
        return getContainer(player).consumeStamina(amount);
    }
    
    @Override
    public void restoreStamina(Player player, double amount) {
        ResourceContainer container = getContainer(player);
        container.addStamina(amount);
        container.clampStamina(getMaxStamina(player));
    }
    
    @Override
    public boolean hasStamina(Player player, double amount) {
        return getCurrentStamina(player) >= amount;
    }
    
    // ==================== 回復相關 ====================
    
    @Override
    public double getHealthRegenRate(Player player) {
        double maxHealth = getMaxHealth(player);
        double baseRate = maxHealth * 0.01; // 1%
        
        if (isIdle(player)) {
            baseRate += maxHealth * 0.05; // 額外 5%
        }
        
        return baseRate;
    }
    
    @Override
    public double getManaRegenRate(Player player) {
        double maxMana = getMaxMana(player);
        double baseRate = maxMana * 0.02; // 2%
        
        if (isIdle(player)) {
            baseRate += maxMana * 0.05; // 額外 5%
        }
        
        return baseRate;
    }
    
    @Override
    public double getStaminaRegenRate(Player player) {
        double maxStamina = getMaxStamina(player);
        double baseRate = maxStamina * 0.05; // 5%
        
        if (isIdle(player)) {
            baseRate += maxStamina * 0.10; // 額外 10%
        }
        
        return baseRate;
    }
    
    @Override
    public boolean isIdle(Player player) {
        return getContainer(player).isIdle(player.level().getGameTime(), IDLE_THRESHOLD_TICKS);
    }
    
    // ==================== 內部方法 ====================

    private boolean hasClientResourceSnapshot(Player player, double maxValue) {
        return player != null && player.level().isClientSide() && maxValue > 0.0D;
    }
    
    private ResourceContainer getContainer(Player player) {
        return RpgPlayerBridge.resources(player);
    }
}

