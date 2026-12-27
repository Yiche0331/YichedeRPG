package com.yichede.yichederrpg.resource;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public class ResourceContainer {
    
    public static final MapCodec<ResourceContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.DOUBLE.fieldOf("currentMana").forGetter(c -> c.currentMana),
                    Codec.DOUBLE.fieldOf("currentStamina").forGetter(c -> c.currentStamina),
                    Codec.LONG.fieldOf("lastMoveTime").forGetter(c -> c.lastMoveTime),
                    Codec.LONG.fieldOf("lastJumpTime").forGetter(c -> c.lastJumpTime),
                    Codec.LONG.fieldOf("lastAttackTime").forGetter(c -> c.lastAttackTime)
            ).apply(instance, (mana, stamina, move, jump, attack) -> {
                ResourceContainer container = new ResourceContainer();
                container.currentMana = mana;
                container.currentStamina = stamina;
                container.lastMoveTime = move;
                container.lastJumpTime = jump;
                container.lastAttackTime = attack;
                return container;
            })
    );
    
    private double currentMana = 50;
    private double currentStamina = 50;
    
    // 靜止狀態追蹤
    private long lastMoveTime = 0;
    private long lastJumpTime = 0;
    private long lastAttackTime = 0;
    
    // ==================== 魔力 ====================
    
    public double getCurrentMana() {
        return currentMana;
    }
    
    public void setCurrentMana(double value) {
        this.currentMana = Math.max(0, value);
    }
    
    public void addMana(double amount) {
        setCurrentMana(currentMana + amount);
    }
    
    public boolean consumeMana(double amount) {
        if (currentMana >= amount) {
            currentMana -= amount;
            return true;
        }
        return false;
    }
    
    public void clampMana(double maxMana) {
        currentMana = Math.min(currentMana, maxMana);
    }
    
    // ==================== 體力 ====================
    
    public double getCurrentStamina() {
        return currentStamina;
    }
    
    public void setCurrentStamina(double value) {
        this.currentStamina = Math.max(0, value);
    }
    
    public void addStamina(double amount) {
        setCurrentStamina(currentStamina + amount);
    }
    
    public boolean consumeStamina(double amount) {
        if (currentStamina >= amount) {
            currentStamina -= amount;
            return true;
        }
        return false;
    }
    
    public void clampStamina(double maxStamina) {
        currentStamina = Math.min(currentStamina, maxStamina);
    }
    
    // ==================== 靜止狀態 ====================
    
    public void onMove(long currentTime) {
        lastMoveTime = currentTime;
    }
    
    public void onJump(long currentTime) {
        lastJumpTime = currentTime;
    }
    
    public void onAttack(long currentTime) {
        lastAttackTime = currentTime;
    }
    
    public boolean isIdle(long currentTime, long idleThreshold) {
        return (currentTime - lastMoveTime > idleThreshold) &&
               (currentTime - lastJumpTime > idleThreshold) &&
               (currentTime - lastAttackTime > idleThreshold);
    }
}
