package com.yichede.yichederrpg.resource;

import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class ResourceEventHandler {
    
    private final ResourceAPIImpl api;
    
    public ResourceEventHandler(ResourceAPIImpl api) {
        this.api = api;
    }
    
    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        
        if (player.level().isClientSide()) {
            return;
        }
        
        ResourceContainer container = RpgPlayerBridge.resources(player);
        long currentTime = player.level().getGameTime();
        
        // 檢測移動
        if (player.getDeltaMovement().lengthSqr() > 0.001) {
            container.onMove(currentTime);
        }
        
        // 每 0.5 秒回復一次（每 10 tick）
        if (currentTime % 10 == 0) {
            // 生命回復（需要飽食度 >= 6）
            if (player.getFoodData().getFoodLevel() >= 6 && !VoidLethalityHandler.shouldBlockHealing(player)) {
                double healthRegen = api.getHealthRegenRate(player) * 0.5; // 半秒回一半
                if (player.getHealth() < api.getMaxHealth(player)) {
                    api.heal(player, healthRegen);
                }
            }
            
            // 魔力回復
            double manaRegen = api.getManaRegenRate(player) * 0.5;
            if (api.getCurrentMana(player) < api.getMaxMana(player)) {
                api.restoreMana(player, manaRegen);
            }
            
            // 體力回復
            double staminaRegen = api.getStaminaRegenRate(player) * 0.5;
            if (api.getCurrentStamina(player) < api.getMaxStamina(player)) {
                api.restoreStamina(player, staminaRegen);
            }
        }
    }
    
    @SubscribeEvent
    public void onPlayerAttack(LivingDamageEvent.Pre event) {
        if (event.getSource().getEntity() instanceof Player player) {
            if (!player.level().isClientSide()) {
                ResourceContainer container = RpgPlayerBridge.resources(player);
                container.onAttack(player.level().getGameTime());
            }
        }
    }
    
    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            ResourceContainer oldContainer = RpgPlayerBridge.resources(event.getOriginal());
            ResourceContainer newContainer = RpgPlayerBridge.resources(event.getEntity());
            
            // 死亡後恢復滿資源
            newContainer.setCurrentMana(api.getMaxMana(event.getEntity()));
            newContainer.setCurrentStamina(api.getMaxStamina(event.getEntity()));
        }
    }
}

