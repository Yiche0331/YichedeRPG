package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;

public final class SkillUpgradeRules {
    private SkillUpgradeRules() {
    }

    public static int booksRequired(int currentLevel) {
        return Math.max(1, currentLevel + 1);
    }

    public static int usesRequired(Skill skill, int currentLevel) {
        if (skill == null || currentLevel <= 0) {
            return 0;
        }
        if (skill.getType() == SkillType.ACTIVE) {
            int cooldown = Math.max(0, skill.getCooldown(currentLevel));
            if (cooldown >= 160) {
                return currentLevel * 20;
            }
            if (cooldown >= 90) {
                return currentLevel * 30;
            }
            return currentLevel * 45;
        }
        if (skill.getPassiveTriggerType() == Skill.PassiveTriggerType.CONTINUOUS) {
            return currentLevel * 60;
        }
        return currentLevel * 100;
    }
}
