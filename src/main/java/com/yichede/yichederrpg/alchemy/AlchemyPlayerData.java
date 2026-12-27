package com.yichede.yichederrpg.alchemy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

public class AlchemyPlayerData {
    public static final MapCodec<AlchemyPlayerData> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.unboundedMap(Codec.STRING, Codec.LONG)
                            .optionalFieldOf("cooldowns", Map.of())
                            .forGetter(data -> data.cooldowns),
                    Codec.unboundedMap(Codec.STRING, AlchemyActiveEffect.CODEC.codec())
                            .optionalFieldOf("activeEffects", Map.of())
                            .forGetter(data -> data.activeEffects),
                    Codec.unboundedMap(Codec.STRING, Codec.DOUBLE)
                            .optionalFieldOf("carry", Map.of())
                            .forGetter(data -> data.carry)
            ).apply(instance, AlchemyPlayerData::new)
    );

    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<String, AlchemyActiveEffect> activeEffects = new HashMap<>();
    private final Map<String, Double> carry = new HashMap<>();

    public AlchemyPlayerData() {
    }

    private AlchemyPlayerData(Map<String, Long> cooldowns,
                              Map<String, AlchemyActiveEffect> activeEffects,
                              Map<String, Double> carry) {
        this.cooldowns.putAll(cooldowns);
        this.activeEffects.putAll(activeEffects);
        this.carry.putAll(carry);
    }

    public boolean isOnCooldown(String pillId, long gameTime) {
        return cooldowns.getOrDefault(pillId, 0L) > gameTime;
    }

    public long cooldownRemaining(String pillId, long gameTime) {
        return Math.max(0L, cooldowns.getOrDefault(pillId, 0L) - gameTime);
    }

    public void setCooldown(String pillId, long endTick) {
        if (endTick <= 0) {
            cooldowns.remove(pillId);
        } else {
            cooldowns.put(pillId, endTick);
        }
    }

    public Optional<AlchemyActiveEffect> getActive(String pillId) {
        return Optional.ofNullable(activeEffects.get(pillId));
    }

    public Collection<AlchemyActiveEffect> activeEffects() {
        return activeEffects.values();
    }

    public boolean applyEffect(AlchemyActiveEffect effect) {
        AlchemyActiveEffect current = activeEffects.get(effect.pillId());
        if (current != null && current.multiplier() > effect.multiplier()) {
            return false;
        }
        activeEffects.put(effect.pillId(), effect);
        return true;
    }

    public void removeEffect(String pillId) {
        activeEffects.remove(pillId);
    }

    public boolean removeExpired(long gameTime) {
        boolean removed = false;
        Iterator<Map.Entry<String, AlchemyActiveEffect>> iterator = activeEffects.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, AlchemyActiveEffect> entry = iterator.next();
            if (entry.getValue().isExpired(gameTime)) {
                iterator.remove();
                removed = true;
            }
        }
        return removed;
    }

    public double getCarry(String key) {
        return carry.getOrDefault(key, 0.0D);
    }

    public void setCarry(String key, double value) {
        if (Math.abs(value) < 0.0001D) {
            carry.remove(key);
        } else {
            carry.put(key, value);
        }
    }

    public void copyCooldownsFrom(AlchemyPlayerData other) {
        cooldowns.clear();
        cooldowns.putAll(other.cooldowns);
    }
}
