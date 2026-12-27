package com.yichede.yichederrpg.attribute;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.api.attribute.AttributeDefinition;
import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import net.minecraft.resources.Identifier;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AttributeContainer {
    
    public static final MapCodec<AttributeContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("baseValues").forGetter(c -> new HashMap<>(c.baseValues)),
                    Codec.INT.fieldOf("availablePoints").forGetter(c -> c.availablePoints),
                    Codec.INT.fieldOf("level").forGetter(c -> c.level)
            ).apply(instance, (baseValues, points, level) -> {
                AttributeContainer container = new AttributeContainer();
                container.baseValues.putAll(baseValues);
                container.availablePoints = points;
                container.level = level;
                return container;
            })
    );
    
    private final Map<String, Double> baseValues = new ConcurrentHashMap<>();
    private final Map<String, List<AttributeModifier>> modifiers = new ConcurrentHashMap<>();
    private record Calculation(double input, AttributeDefinition definition, double result) {}
    private final Map<String, Calculation> cachedValues = new ConcurrentHashMap<>();
    
    private int availablePoints = 0;
    private int level = 1;
    // Network acknowledgements must never make a stale combat calculation valid.
    private boolean pendingSync = true;
    private boolean pendingApplication = true;
    private int armor = -1;
    private int resistance = -1;
    
    // ==================== 基礎值操作 ====================
    
    public double getBaseValue(String attributeId) {
        return baseValues.getOrDefault(attributeId, 0.0);
    }
    
    public void setBaseValue(String attributeId, double value) {
        Double previous = baseValues.put(attributeId, value);
        if (previous == null || Double.compare(previous, value) != 0) {
            markDirty(attributeId);
        }
    }
    
    public void addBaseValue(String attributeId, double amount) {
        setBaseValue(attributeId, getBaseValue(attributeId) + amount);
    }
    
    // ==================== 修改器操作 ====================
    
    public void addModifier(String attributeId, AttributeModifier modifier) {
        modifiers.computeIfAbsent(attributeId, k -> new ArrayList<>()).add(modifier);
        modifiers.get(attributeId).sort(Comparator.comparingInt(AttributeModifier::priority));
        markDirty(attributeId);
    }
    
    public void removeModifier(String attributeId, Identifier modifierId) {
        List<AttributeModifier> list = modifiers.get(attributeId);
        if (list != null && list.removeIf(m -> m.id().equals(modifierId))) {
            if (list.isEmpty()) {
                modifiers.remove(attributeId);
            }
            markDirty(attributeId);
        }
    }
    
    public void clearModifiers(String attributeId) {
        if (modifiers.remove(attributeId) != null) {
            markDirty(attributeId);
        }
    }
    
    public List<AttributeModifier> getModifiers(String attributeId) {
        return modifiers.getOrDefault(attributeId, Collections.emptyList());
    }
    
    // ==================== 計算值 ====================
    
    public double getValue(String attributeId, AttributeDefinition definition) {
        double base = getBaseValue(attributeId);
        if (base == 0 && definition != null) {
            base = definition.defaultValue();
        }
        
        return getValueWithBase(attributeId, base, definition);
    }

    public double getValueWithBase(String attributeId, double baseValue, AttributeDefinition definition) {
        Calculation cached = cachedValues.get(attributeId);
        if (cached != null && cached.definition == definition && Double.compare(cached.input, baseValue) == 0) {
            return cached.result;
        }
        double value = computeWithModifiers(attributeId, baseValue, definition);
        cachedValues.put(attributeId, new Calculation(baseValue, definition, value));
        return value;
    }
    
    private double computeWithModifiers(String attributeId, double base, AttributeDefinition definition) {
        List<AttributeModifier> mods = getModifiers(attributeId);
        if (mods.isEmpty()) {
            return clampValue(base, definition);
        }
        
        double additive = 0;
        double multiplyBase = 0;
        double multiplyTotal = 1;
        double multiplyFinal = 1;
        
        for (AttributeModifier mod : mods) {
            switch (mod.operation()) {
                case ADDITIVE -> additive += mod.value();
                case MULTIPLY_BASE -> multiplyBase += mod.value();
                case MULTIPLY_TOTAL -> multiplyTotal *= mod.value();
                case MULTIPLY_FINAL -> multiplyFinal *= mod.value();
            }
        }
        
        double result = (base + additive) * (1 + multiplyBase) * multiplyTotal * multiplyFinal;
        return clampValue(result, definition);
    }
    
    private double clampValue(double value, AttributeDefinition definition) {
        if (definition != null) {
            return definition.clamp(value);
        }
        return value;
    }
    
    // ==================== 屬性點 ====================
    
    public int getAvailablePoints() {
        return availablePoints;
    }
    
    public void setAvailablePoints(int points) {
        int updated = Math.max(0, points);
        if (availablePoints != updated) pendingSync = true;
        availablePoints = updated;
    }
    
    public void addAvailablePoints(int points) {
        setAvailablePoints(availablePoints + points);
    }
    
    public boolean spendPoints(int points) {
        if (availablePoints >= points) {
            setAvailablePoints(availablePoints - points);
            return true;
        }
        return false;
    }
    
    // ==================== 等級 ====================
    
    public int getLevel() {
        return level;
    }
    
    public void setLevel(int level) {
        this.level = Math.max(1, level);
    }
    
    // ==================== 髒標記 ====================
    
    public void markDirty(String attributeId) {
        cachedValues.remove(attributeId);
        pendingApplication = pendingSync = true;
    }
    
    public void markAllDirty() {
        cachedValues.clear();
        pendingApplication = pendingSync = true;
    }
    
    public void markClean() {
        pendingSync = false;
    }
    
    public boolean isDirty() {
        return pendingSync;
    }

    boolean takeApplication() {
        boolean needed = pendingApplication;
        pendingApplication = false;
        return needed;
    }

    // Combat reads its live inputs immediately. Also notify the panel on status transitions.
    void observeDefense(int armorNow, int resistanceNow) {
        if (armor != armorNow || resistance != resistanceNow) {
            armor = armorNow;
            resistance = resistanceNow;
            pendingSync = true;
        }
    }
    
    public void reset(Map<String, AttributeDefinition> definitions) {
        int refundedPoints = 0;
        for (AttributeDefinition def : definitions.values()) {
            if (def.isPrimary()) {
                refundedPoints += Math.max(0, (int) Math.floor(getBaseValue(def.id()) - def.defaultValue()));
            }
        }

        baseValues.clear();
        
        for (AttributeDefinition def : definitions.values()) {
            if (def.isPrimary()) {
                baseValues.put(def.id(), def.defaultValue());
            }
        }
        
        availablePoints += refundedPoints;
        
        markAllDirty();
    }
}
