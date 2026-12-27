package com.yichede.yichederrpg.api.refine;

public record RefineBonus(
    int level,
    double attackBonus,
    double defenseBonus,
    double healthBonus,
    double damageReduction,
    boolean hasGlow,
    boolean hasParticles,
    boolean hasAura
) {
    
    public static RefineBonus NONE = new RefineBonus(0, 0, 0, 0, 0, false, false, false);
    
    public static RefineBonus forWeapon(int level) {
        if (level <= 0) return NONE;
        
        double attack = 0;
        
        // 基礎加成：每級 2%
        attack = level * 2.0;
        
        // 里程碑加成
        if (level >= 7) attack += 5.0;
        if (level >= 12) attack += 10.0;
        if (level >= 15) attack += 15.0;
        if (level >= 20) attack += 25.0;
        
        boolean glow = level >= 7;
        boolean particles = level >= 10;
        boolean aura = level >= 20;
        
        return new RefineBonus(level, attack, 0, 0, 0, glow, particles, aura);
    }
    
    public static RefineBonus forArmor(int level) {
        if (level <= 0) return NONE;
        
        double defense = 0;
        double health = 0;
        double reduction = 0;
        
        // 基礎加成：每級 2% 防禦，1% 生命
        defense = level * 2.0;
        health = level * 1.0;
        
        // 里程碑加成
        if (level >= 5) reduction += 3.0;
        if (level >= 10) reduction += 5.0;
        if (level >= 15) reduction += 8.0;
        if (level >= 20) reduction += 15.0;
        
        boolean glow = level >= 7;
        boolean particles = level >= 10;
        boolean aura = level >= 20;
        
        return new RefineBonus(level, 0, defense, health, reduction, glow, particles, aura);
    }
    
    public boolean hasBonus() {
        return level > 0;
    }
    
    public double getTotalAttackPercent() {
        return attackBonus;
    }
    
    public double getTotalDefensePercent() {
        return defenseBonus;
    }
    
    public double getTotalHealthPercent() {
        return healthBonus;
    }
    
    public double getTotalDamageReduction() {
        return damageReduction;
    }
}

