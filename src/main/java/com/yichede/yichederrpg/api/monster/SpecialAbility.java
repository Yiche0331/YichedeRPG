package com.yichede.yichederrpg.api.monster;

import com.yichede.yichederrpg.api.Rarity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public abstract class SpecialAbility {
    
    protected final Identifier id;
    protected final Component displayName;
    protected final Rarity minimumRarity;
    protected final int cooldownTicks;
    
    public SpecialAbility(Identifier id, Component displayName, 
                          Rarity minimumRarity, int cooldownTicks) {
        this.id = id;
        this.displayName = displayName;
        this.minimumRarity = minimumRarity;
        this.cooldownTicks = cooldownTicks;
    }
    
    // ==================== 基本信息 ====================
    
    public Identifier getId() {
        return id;
    }
    
    public String getStringId() {
        return id.toString();
    }
    
    public Component getDisplayName() {
        return displayName;
    }
    
    public Rarity getMinimumRarity() {
        return minimumRarity;
    }
    
    public int getCooldownTicks() {
        return cooldownTicks;
    }
    
    // ==================== 能力執行 ====================
    
    public abstract void execute(LivingEntity monster, Player target);
    
    public boolean canUse(LivingEntity monster, Player target) {
        return target != null && monster.distanceTo(target) < 32;
    }

    protected boolean shouldAffectPlayer(LivingEntity monster) {
        return monster.isAlive();
    }
    
    public void tick(LivingEntity monster) {}
    
    public void onHurt(LivingEntity monster, float damage, Player attacker) {}
    
    public void onLowHealth(LivingEntity monster, float healthPercent) {}
}

