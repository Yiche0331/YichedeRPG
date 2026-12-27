package com.yichede.yichederrpg.api.monster;

import com.yichede.yichederrpg.api.Rarity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IMonsterAPI {
    
    // ==================== 稀有度相關 ====================
    
    Rarity getRarity(LivingEntity entity);
    
    void setRarity(LivingEntity entity, Rarity rarity);
    
    boolean isRPGMonster(LivingEntity entity);
    
    // ==================== 特殊能力相關 ====================
    
    void registerSpecialAbility(SpecialAbility ability);
    
    Optional<SpecialAbility> getSpecialAbility(String abilityId);
    
    Collection<SpecialAbility> getAllSpecialAbilities();
    
    void addAbility(LivingEntity entity, String abilityId);
    
    List<String> getAbilities(LivingEntity entity);
    
    boolean hasAbility(LivingEntity entity, String abilityId);
    
    // ==================== Boss 相關 ====================
    
    void registerBoss(BossDefinition boss);
    
    Optional<BossDefinition> getBoss(String bossId);
    
    void spawnBoss(String bossId, Level level, BlockPos pos);
    
    boolean isBoss(LivingEntity entity);
    
    int getWorldBossKillCount(Level level);
    
    void incrementWorldBossKillCount(Level level);
    
    // ==================== 怪物屬性 ====================
    
    void applyRarityScaling(LivingEntity entity, Rarity rarity);
    
    double getExperienceMultiplier(LivingEntity entity);

    double getDefenseRating(LivingEntity entity);

    int getMonsterLevel(LivingEntity entity);
    
    // ==================== 怪物等級系統 ====================
    
    int calculateLevelByDistance(double x, double z);
    
    void initializeMonster(net.minecraft.world.entity.Mob mob, int level);

    void initializeMonster(net.minecraft.world.entity.Mob mob, int level, Rarity forcedRarity);
}
