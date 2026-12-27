package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.api.skill.SkillType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public abstract class ActiveSkill extends Skill {
    
    protected final int baseCooldown;
    protected final int baseManaCost;
    protected final float castRange;
    
    public ActiveSkill(Identifier id, Component displayName, Rarity rarity, int maxLevel,
                      int baseCooldown, int baseManaCost, float castRange) {
        super(id, displayName, SkillType.ACTIVE, rarity, maxLevel);
        this.baseCooldown = baseCooldown;
        this.baseManaCost = baseManaCost;
        this.castRange = castRange;
    }
    
    public ActiveSkill(Identifier id, Component displayName, Rarity rarity,
                      int baseCooldown, int baseManaCost) {
        this(id, displayName, rarity, 5, baseCooldown, baseManaCost, 16.0f);
    }
    
    @Override
    public int getManaCost(int level) {
        // Comment removed: encoding was corrupted.
        return baseManaCost + (level - 1) * (baseManaCost / 10);
    }
    
    @Override
    public int getCooldown(int level) {
        // Comment removed: encoding was corrupted.
        int reduction = (level - 1) * 2; // Reduce cooldown by 2% per level after level 1.
        return baseCooldown * (100 - Math.min(reduction, 30)) / 100;
    }
    
    public float getCastRange() {
        return castRange;
    }
    
    @Override
    public abstract SkillCastResult cast(Player player, int level);
    
    protected boolean isInRange(Player player, double targetX, double targetY, double targetZ) {
        double distance = player.distanceToSqr(targetX, targetY, targetZ);
        return distance <= castRange * castRange;
    }
    
    @Override
    public PassiveTriggerType getPassiveTriggerType() {
        return PassiveTriggerType.NONE;
    }
}
