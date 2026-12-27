package com.yichede.yichederrpg.lifeskill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.EnumMap;
import java.util.Map;

public class LifeSkillContainer {

    public static final MapCodec<LifeSkillContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("levels").forGetter(c -> c.serializeLevels()),
                    Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("exp").forGetter(c -> c.serializeExp())
            ).apply(instance, (levels, exp) -> {
                LifeSkillContainer container = new LifeSkillContainer();
                container.deserializeLevels(levels);
                container.deserializeExp(exp);
                return container;
            })
    );

    private static final int MAX_LEVEL = 100;

    private final EnumMap<LifeSkillType, Integer> levels = new EnumMap<>(LifeSkillType.class);
    private final EnumMap<LifeSkillType, Double> exp = new EnumMap<>(LifeSkillType.class);

    public LifeSkillContainer() {
        for (LifeSkillType type : LifeSkillType.values()) {
            levels.put(type, 1);
            exp.put(type, 0.0);
        }
    }

    public int getLevel(LifeSkillType type) {
        return levels.getOrDefault(type, 1);
    }

    public double getExp(LifeSkillType type) {
        return exp.getOrDefault(type, 0.0);
    }

    public double getRequiredExp(LifeSkillType type) {
        int level = getLevel(type);
        return getRequiredExpByLevel(level);
    }

    public int addExp(LifeSkillType type, double amount) {
        if (amount <= 0) {
            return 0;
        }

        int level = getLevel(type);
        if (level >= MAX_LEVEL) {
            return 0;
        }

        double currentExp = getExp(type) + amount;
        int levelUps = 0;

        while (level < MAX_LEVEL) {
            double required = getRequiredExpByLevel(level);
            if (currentExp < required) {
                break;
            }
            currentExp -= required;
            level++;
            levelUps++;
        }

        levels.put(type, level);
        exp.put(type, level >= MAX_LEVEL ? 0.0 : currentExp);
        return levelUps;
    }

    private double getRequiredExpByLevel(int level) {
        return 50.0 + (level - 1) * 25.0;
    }

    private Map<String, Integer> serializeLevels() {
        Map<String, Integer> out = new java.util.HashMap<>();
        for (LifeSkillType type : LifeSkillType.values()) {
            out.put(type.id(), getLevel(type));
        }
        return out;
    }

    private Map<String, Double> serializeExp() {
        Map<String, Double> out = new java.util.HashMap<>();
        for (LifeSkillType type : LifeSkillType.values()) {
            out.put(type.id(), getExp(type));
        }
        return out;
    }

    private void deserializeLevels(Map<String, Integer> source) {
        for (LifeSkillType type : LifeSkillType.values()) {
            int value = source.getOrDefault(type.id(), 1);
            levels.put(type, Math.max(1, Math.min(MAX_LEVEL, value)));
        }
    }

    private void deserializeExp(Map<String, Double> source) {
        for (LifeSkillType type : LifeSkillType.values()) {
            double value = source.getOrDefault(type.id(), 0.0);
            exp.put(type, Math.max(0.0, value));
        }
    }
}
