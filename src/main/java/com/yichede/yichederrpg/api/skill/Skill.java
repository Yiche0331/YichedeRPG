package com.yichede.yichederrpg.api.skill;

import com.yichede.yichederrpg.api.Rarity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public abstract class Skill {
    
    protected final Identifier id;
    protected final Component displayName;
    protected final SkillType type;
    protected final Rarity rarity;
    protected final int maxLevel;
    
    public Skill(Identifier id, Component displayName, SkillType type, Rarity rarity, int maxLevel) {
        this.id = id;
        this.displayName = displayName;
        this.type = type;
        this.rarity = rarity;
        this.maxLevel = maxLevel;
    }
    
    public Skill(Identifier id, Component displayName, SkillType type, Rarity rarity) {
        this(id, displayName, type, rarity, 5);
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
    
    public SkillType getType() {
        return type;
    }
    
    public Rarity getRarity() {
        return rarity;
    }
    
    public int getMaxLevel() {
        return maxLevel;
    }
    
    // ==================== 技能數值（可根據等級變化） ====================
    
    public abstract int getManaCost(int level);

    public int getStaminaCost(int level) {
        return 0;
    }
    
    public abstract int getCooldown(int level);
    
    public abstract Component getDescription(int level);
    
    // ==================== 技能執行 ====================
    
    public SkillCastResult cast(Player player, int level) {
        return SkillCastResult.success();
    }
    
    public boolean canCast(Player player, int level) {
        return true;
    }
    
    // ==================== 被動技能相關 ====================
    
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        // 預設不做任何事
    }
    
    public void onPassiveTick(Player player, int level) {
        // 預設不做任何事
    }
    
    public float modifyOutgoingProjectileDamage(Player player, int level, float damage, net.minecraft.world.entity.LivingEntity target) {
        return damage;
    }


    public PassiveTriggerType getPassiveTriggerType() {
        return PassiveTriggerType.NONE;
    }
    
    public enum PassiveTriggerType {
        NONE,           // 非觸發型
        ON_HURT,        // 受傷時
        ON_ATTACK,      // 攻擊時
        ON_KILL,        // 擊殺時
        ON_EVASION,     // 閃避時
        ON_BLOCK,       // 格擋時
        ON_CRITICAL,    // 暴擊時
        ON_SKILL_CAST,  // skill cast
        ON_PROJECTILE_HIT,
        CONTINUOUS      // 持續型
    }
}
