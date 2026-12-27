package com.yichede.yichederrpg.skilltree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Predicate;

public class SkillTreeContainer {
    public static final MapCodec<SkillTreeContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.unboundedMap(Codec.STRING, Codec.INT)
                            .optionalFieldOf("nodeRanks", Map.of())
                            .forGetter(c -> new HashMap<>(c.nodeRanks))
            ).apply(instance, ranks -> {
                SkillTreeContainer container = new SkillTreeContainer();
                ranks.forEach((nodeId, rank) -> container.nodeRanks.put(nodeId, Math.max(0, rank)));
                return container;
            })
    );

    private final Map<String, Integer> nodeRanks = new HashMap<>();

    public int getRank(String nodeId) {
        return nodeRanks.getOrDefault(nodeId, 0);
    }

    public void setRank(String nodeId, int rank) {
        int safeRank = Math.max(0, rank);
        if (safeRank <= 0) {
            nodeRanks.remove(nodeId);
        } else {
            nodeRanks.put(nodeId, safeRank);
        }
    }

    public boolean increaseRank(String nodeId, int maxRank) {
        int current = getRank(nodeId);
        if (current >= maxRank) {
            return false;
        }
        setRank(nodeId, current + 1);
        return true;
    }

    public int spentPoints() {
        return nodeRanks.values().stream().mapToInt(value -> Math.max(0, value)).sum();
    }

    public Map<String, Integer> allRanks() {
        return Collections.unmodifiableMap(nodeRanks);
    }

    public void clear() {
        nodeRanks.clear();
    }

    public void removeIf(Predicate<String> predicate) {
        Iterator<String> iterator = nodeRanks.keySet().iterator();
        while (iterator.hasNext()) {
            if (predicate.test(iterator.next())) {
                iterator.remove();
            }
        }
    }

    public void copyFrom(SkillTreeContainer other) {
        nodeRanks.clear();
        nodeRanks.putAll(other.nodeRanks);
    }
}
