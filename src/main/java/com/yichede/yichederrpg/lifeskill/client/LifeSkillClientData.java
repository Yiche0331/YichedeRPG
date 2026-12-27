package com.yichede.yichederrpg.lifeskill.client;

import com.yichede.yichederrpg.lifeskill.LifeSkillType;

import java.util.HashMap;
import java.util.Map;

public final class LifeSkillClientData {

    private static final int MAX_LEVEL = 100;
    private static final Map<String, Integer> LEVELS = new HashMap<>();
    private static final Map<String, Double> EXP = new HashMap<>();

    private LifeSkillClientData() {}

    public static void update(Map<String, Integer> levels, Map<String, Double> exp) {
        LEVELS.clear();
        LEVELS.putAll(levels);
        EXP.clear();
        EXP.putAll(exp);
    }

    public static int getLevel(LifeSkillType type) {
        return LEVELS.getOrDefault(type.id(), 1);
    }

    public static double getExp(LifeSkillType type) {
        return EXP.getOrDefault(type.id(), 0.0);
    }

    public static double getRequiredExp(LifeSkillType type) {
        int level = getLevel(type);
        if (level >= MAX_LEVEL) {
            return 0.0;
        }
        return 50.0 + (level - 1) * 25.0;
    }
}
