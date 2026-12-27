package com.yichede.yichederrpg.api.monster;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

import java.util.List;

public record BossDefinition(
    Identifier id,
    Component displayName,
    EntityType<?> entityType,
    BossType bossType,
    double healthMultiplier,
    double damageMultiplier,
    float sizeMultiplier,
    List<String> abilities,
    List<BossPhase> phases,
    int despawnTime
) {
    
    public enum BossType {
        FIXED,      // 固定 Boss（特定地點刷新）
        WORLD,      // 世界 Boss（全服公告）
        SUMMON      // 召喚 Boss（玩家召喚）
    }
    
    public record BossPhase(
        double healthThreshold,
        List<String> abilities,
        double damageMultiplier,
        Component phaseMessage
    ) {}
    
    public static Builder builder(Identifier id, Component displayName, EntityType<?> entityType) {
        return new Builder(id, displayName, entityType);
    }
    
    public static class Builder {
        private final Identifier id;
        private final Component displayName;
        private final EntityType<?> entityType;
        private BossType bossType = BossType.FIXED;
        private double healthMultiplier = 50.0;
        private double damageMultiplier = 5.0;
        private float sizeMultiplier = 2.0f;
        private List<String> abilities = List.of();
        private List<BossPhase> phases = List.of();
        private int despawnTime = 36000; // 30 分鐘
        
        private Builder(Identifier id, Component displayName, EntityType<?> entityType) {
            this.id = id;
            this.displayName = displayName;
            this.entityType = entityType;
        }
        
        public Builder bossType(BossType type) {
            this.bossType = type;
            return this;
        }
        
        public Builder healthMultiplier(double multiplier) {
            this.healthMultiplier = multiplier;
            return this;
        }
        
        public Builder damageMultiplier(double multiplier) {
            this.damageMultiplier = multiplier;
            return this;
        }
        
        public Builder sizeMultiplier(float multiplier) {
            this.sizeMultiplier = multiplier;
            return this;
        }
        
        public Builder abilities(List<String> abilities) {
            this.abilities = abilities;
            return this;
        }
        
        public Builder phases(List<BossPhase> phases) {
            this.phases = phases;
            return this;
        }
        
        public Builder despawnTime(int ticks) {
            this.despawnTime = ticks;
            return this;
        }
        
        public BossDefinition build() {
            return new BossDefinition(id, displayName, entityType, bossType,
                    healthMultiplier, damageMultiplier, sizeMultiplier,
                    abilities, phases, despawnTime);
        }
    }
}

