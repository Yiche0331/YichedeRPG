package com.yichede.yichederrpg.skill.client;

import com.yichede.yichederrpg.api.skill.LearnedSkill;
import java.util.*;

public class SkillClientData {
    private static Map<String, Integer> learnedSkills = new HashMap<>();
    private static Map<String, Integer> usageCounts = new HashMap<>();
    private static Map<String, Integer> booksUsed = new HashMap<>();
    private static List<String> equippedActive = new ArrayList<>();
    private static List<String> equippedPassive = new ArrayList<>();
    private static Map<String, Long> cooldowns = new HashMap<>();
    private static Map<String, String> equippedRunes = new HashMap<>();
    private static Map<String, Integer> unlockedRuneLevels = new HashMap<>();
    private static boolean gmTestMode = false;

    public static void update(Map<String, Integer> learned, List<String> equipped, Map<String, Long> cd) {
        learnedSkills = new HashMap<>(learned);
        equippedActive = new ArrayList<>();
        equippedPassive = new ArrayList<>(equipped);
        cooldowns = new HashMap<>(cd);
    }

    public static void update(Map<String, Integer> learned, Map<String, Integer> usage, Map<String, Integer> books, List<String> equipped, Map<String, Long> cd) {
        update(learned, usage, books, List.of(), equipped, cd);
    }

    public static void update(Map<String, Integer> learned, Map<String, Integer> usage, Map<String, Integer> books,
                              List<String> active, List<String> passive, Map<String, Long> cd) {
        update(learned, usage, books, active, passive, cd, false);
    }

    public static void update(Map<String, Integer> learned, Map<String, Integer> usage, Map<String, Integer> books,
                              List<String> active, List<String> passive, Map<String, Long> cd, boolean gmMode) {
        learnedSkills = new HashMap<>(learned);
        usageCounts = new HashMap<>(usage);
        booksUsed = new HashMap<>(books);
        equippedActive = new ArrayList<>(active);
        equippedPassive = new ArrayList<>(passive);
        cooldowns = new HashMap<>(cd);
        gmTestMode = gmMode;
    }

    public static Map<String, Integer> getLearnedSkills() {
        return learnedSkills;
    }

    public static List<String> getEquippedActive() {
        return equippedActive;
    }

    public static List<String> getEquippedPassive() {
        return equippedPassive;
    }

    public static Map<String, Long> getCooldowns() {
        return cooldowns;
    }
    
    public static boolean hasLearned(String skillId) {
        return learnedSkills.containsKey(skillId);
    }
    
    public static int getLevel(String skillId) {
        return learnedSkills.getOrDefault(skillId, 0);
    }

    public static int getUsageCount(String skillId) {
        return usageCounts.getOrDefault(skillId, 0);
    }

    public static int getBooksUsed(String skillId) {
        return booksUsed.getOrDefault(skillId, 0);
    }

    public static void updateRunes(Map<String, String> equipped, Map<String, Integer> unlockedLevels) {
        equippedRunes = new HashMap<>(equipped);
        unlockedRuneLevels = new HashMap<>(unlockedLevels);
    }

    public static Map<String, String> getEquippedRunes() {
        return equippedRunes;
    }

    public static String getEquippedRune(String skillId) {
        return equippedRunes.getOrDefault(skillId, "");
    }

    public static Map<String, Integer> getUnlockedRuneLevels() {
        return unlockedRuneLevels;
    }

    public static boolean hasUnlockedRune(String runeId) {
        return getRuneLevel(runeId) > 0;
    }

    public static int getRuneLevel(String runeId) {
        return unlockedRuneLevels.getOrDefault(runeId, 0);
    }

    public static boolean isGmTestMode() {
        return gmTestMode;
    }

}
