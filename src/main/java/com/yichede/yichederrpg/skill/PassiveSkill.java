package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public abstract class PassiveSkill extends Skill {
    
    protected final PassiveTriggerType triggerType;

    public PassiveSkill(Identifier id, Component displayName, Rarity rarity, int maxLevel, PassiveTriggerType triggerType) {
        super(id, displayName, SkillType.PASSIVE, rarity, maxLevel);
        this.triggerType = triggerType;
    }

    public PassiveSkill(Identifier id, Component displayName, Rarity rarity, PassiveTriggerType triggerType) {
        this(id, displayName, rarity, 5, triggerType);
    }

    @Override
    public PassiveTriggerType getPassiveTriggerType() {
        return triggerType;
    }

    // 預設魔力消耗為 0
    @Override
    public int getManaCost(int level) {
        return 0;
    }

    // 預設冷卻為 0
    @Override
    public int getCooldown(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 0;
    }
}
