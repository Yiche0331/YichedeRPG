package com.yichede.yichederrpg.item;

import net.minecraft.network.chat.Component;

public enum SkillTalismanTier {
    LOW("low", "item.yichederrpg.skill_talisman_tier.low", 1),
    MID("mid", "item.yichederrpg.skill_talisman_tier.mid", 3),
    HIGH("high", "item.yichederrpg.skill_talisman_tier.high", 5);

    private final String id;
    private final String translationKey;
    private final int maxUses;

    SkillTalismanTier(String id, String translationKey, int maxUses) {
        this.id = id;
        this.translationKey = translationKey;
        this.maxUses = maxUses;
    }

    public String id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable(translationKey);
    }

    public int maxUses() {
        return maxUses;
    }
}
