package com.yichede.yichederrpg.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.api.skill.LearnedSkill;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SkillContainer {
    public static final int ACTIVE_SKILL_SLOTS = 10;
    public static final int PASSIVE_SKILL_SLOTS = 6;

    public static final MapCodec<SkillContainer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.unboundedMap(Codec.STRING, LearnedSkill.CODEC)
                            .fieldOf("learnedSkills")
                            .forGetter(c -> new HashMap<>(c.learnedSkills)),
                    Codec.STRING.listOf()
                            .fieldOf("equippedPassive")
                            .forGetter(c -> new ArrayList<>(c.equippedPassiveSkills)),
                    Codec.STRING.listOf()
                            .optionalFieldOf("equippedActive", List.of())
                            .forGetter(c -> new ArrayList<>(c.equippedActiveSkills)),
                    Codec.unboundedMap(Codec.STRING, Codec.STRING)
                            .optionalFieldOf("equippedRunes", Map.of())
                            .forGetter(c -> new HashMap<>(c.equippedRunesBySkill)),
                    Codec.unboundedMap(Codec.STRING, Codec.INT)
                            .optionalFieldOf("unlockedRuneLevels", Map.of())
                            .forGetter(c -> new HashMap<>(c.unlockedRuneLevels)),
                    Codec.BOOL
                            .optionalFieldOf("gmTestMode", false)
                            .forGetter(c -> c.gmTestMode)
            ).apply(instance, (learned, passive, active, equippedRunes, unlockedRuneLevels, gmTestMode) -> {
                SkillContainer container = new SkillContainer();
                container.learnedSkills.putAll(learned);
                container.copyIntoSlots(container.equippedPassiveSkills, passive);
                container.copyIntoSlots(container.equippedActiveSkills, active);
                equippedRunes.forEach(container::setEquippedRune);
                unlockedRuneLevels.forEach(container::unlockRune);
                container.gmTestMode = gmTestMode;
                return container;
            })
    );

    private final Map<String, LearnedSkill> learnedSkills = new HashMap<>();
    private final List<String> equippedActiveSkills = new ArrayList<>(ACTIVE_SKILL_SLOTS);
    private final List<String> equippedPassiveSkills = new ArrayList<>(PASSIVE_SKILL_SLOTS);
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<String, String> equippedRunesBySkill = new HashMap<>();
    private final Map<String, Integer> unlockedRuneLevels = new HashMap<>();
    private boolean gmTestMode = false;

    private long lastPassiveGCD = 0;

    public SkillContainer() {
        fillSlots(equippedActiveSkills, ACTIVE_SKILL_SLOTS);
        fillSlots(equippedPassiveSkills, PASSIVE_SKILL_SLOTS);
    }

    public boolean hasLearned(String skillId) {
        return learnedSkills.containsKey(skillId);
    }

    public LearnedSkill getLearnedSkill(String skillId) {
        return learnedSkills.get(skillId);
    }

    public void learnSkill(String skillId) {
        if (!hasLearned(skillId)) {
            learnedSkills.put(skillId, LearnedSkill.create(skillId));
        }
    }

    public void updateLearnedSkill(String skillId, LearnedSkill skill) {
        learnedSkills.put(skillId, skill);
    }

    public boolean forgetSkill(String skillId) {
        if (learnedSkills.remove(skillId) == null) {
            return false;
        }
        clearEquippedSkill(equippedActiveSkills, skillId);
        clearEquippedSkill(equippedPassiveSkills, skillId);
        equippedRunesBySkill.remove(skillId);
        cooldowns.remove(skillId);
        return true;
    }

    public Collection<LearnedSkill> getAllLearnedSkills() {
        return learnedSkills.values();
    }

    public List<String> getEquippedActiveSkills() {
        return Collections.unmodifiableList(equippedActiveSkills);
    }

    public void equipActiveSkill(String skillId, int slot) {
        setSlot(equippedActiveSkills, slot, skillId);
    }

    public void unequipActiveSkill(int slot) {
        setSlot(equippedActiveSkills, slot, "");
    }

    public List<String> getEquippedPassiveSkills() {
        return Collections.unmodifiableList(equippedPassiveSkills);
    }

    public void equipPassiveSkill(String skillId, int slot) {
        setSlot(equippedPassiveSkills, slot, skillId);
    }

    public void unequipPassiveSkill(int slot) {
        setSlot(equippedPassiveSkills, slot, "");
    }

    public void unequipAllSkills() {
        clearSlots(equippedActiveSkills);
        clearSlots(equippedPassiveSkills);
    }

    public Map<String, String> getEquippedRunes() {
        return Collections.unmodifiableMap(equippedRunesBySkill);
    }

    public String getEquippedRune(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return "";
        }
        return equippedRunesBySkill.getOrDefault(skillId, "");
    }

    public void setEquippedRune(String skillId, String runeId) {
        if (skillId == null || skillId.isBlank()) {
            return;
        }
        if (runeId == null || runeId.isBlank()) {
            equippedRunesBySkill.remove(skillId);
            return;
        }
        equippedRunesBySkill.put(skillId, runeId);
    }

    public void clearEquippedRune(String skillId) {
        if (skillId != null && !skillId.isBlank()) {
            equippedRunesBySkill.remove(skillId);
        }
    }

    public Map<String, Integer> getUnlockedRuneLevels() {
        return Collections.unmodifiableMap(unlockedRuneLevels);
    }

    public boolean hasUnlockedRune(String runeId) {
        return getRuneLevel(runeId) > 0;
    }

    public int getRuneLevel(String runeId) {
        if (runeId == null || runeId.isBlank()) {
            return 0;
        }
        return unlockedRuneLevels.getOrDefault(runeId, 0);
    }

    public void unlockRune(String runeId, int level) {
        if (runeId == null || runeId.isBlank() || level <= 0) {
            return;
        }
        unlockedRuneLevels.merge(runeId, level, Math::max);
    }

    public boolean isGmTestMode() {
        return gmTestMode;
    }

    public void setGmTestMode(boolean gmTestMode) {
        this.gmTestMode = gmTestMode;
    }

    public void setCooldown(String skillId, long endTime) {
        cooldowns.put(skillId, endTime);
    }

    public void clearCooldowns() {
        cooldowns.clear();
        lastPassiveGCD = 0;
    }

    public long getCooldownEnd(String skillId) {
        return cooldowns.getOrDefault(skillId, 0L);
    }

    public Map<String, Long> getAllCooldowns() {
        return Collections.unmodifiableMap(cooldowns);
    }

    public boolean isOnCooldown(String skillId, long currentTime) {
        return currentTime < getCooldownEnd(skillId);
    }

    public long getCooldownRemaining(String skillId, long currentTime) {
        return Math.max(0, getCooldownEnd(skillId) - currentTime);
    }

    public void setPassiveGCD(long endTime) {
        lastPassiveGCD = endTime;
    }

    public boolean isPassiveGCDReady(long currentTime) {
        return currentTime >= lastPassiveGCD;
    }

    public void copyFrom(SkillContainer other) {
        learnedSkills.clear();
        learnedSkills.putAll(other.learnedSkills);
        copyIntoSlots(equippedActiveSkills, other.equippedActiveSkills);
        copyIntoSlots(equippedPassiveSkills, other.equippedPassiveSkills);
        equippedRunesBySkill.clear();
        equippedRunesBySkill.putAll(other.equippedRunesBySkill);
        unlockedRuneLevels.clear();
        unlockedRuneLevels.putAll(other.unlockedRuneLevels);
        gmTestMode = other.gmTestMode;
    }

    private static void fillSlots(List<String> slots, int size) {
        for (int i = 0; i < size; i++) {
            slots.add("");
        }
    }

    private static void setSlot(List<String> slots, int slot, String skillId) {
        if (slot >= 0 && slot < slots.size()) {
            slots.set(slot, skillId == null ? "" : skillId);
        }
    }

    private static void copyIntoSlots(List<String> target, List<String> source) {
        for (int i = 0; i < target.size(); i++) {
            target.set(i, i < source.size() ? source.get(i) : "");
        }
    }

    private static void clearSlots(List<String> slots) {
        for (int i = 0; i < slots.size(); i++) {
            slots.set(i, "");
        }
    }

    private static void clearEquippedSkill(List<String> slots, String skillId) {
        for (int i = 0; i < slots.size(); i++) {
            if (skillId.equals(slots.get(i))) {
                slots.set(i, "");
            }
        }
    }
}
