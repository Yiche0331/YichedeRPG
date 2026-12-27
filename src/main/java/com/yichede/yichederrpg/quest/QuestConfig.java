package com.yichede.yichederrpg.quest;

import java.util.*;

public class QuestConfig {
    
    public static final int MAX_ACTIVE_QUESTS = 5;

    // Comment removed: encoding was corrupted.
    
    public static final Map<String, String> MOD_ORE_DROP_MAPPING = new HashMap<>(Map.ofEntries(
        // Example: map ores from other mods to their processed drops.
        // Example: Map.entry("modid:custom_ore", "modid:custom_gem")
    ));
    
    public static final Set<String> MOD_FOOD_LIST = new HashSet<>(Arrays.asList(
        // Comment removed: encoding was corrupted.
        // Example: "modid:custom_food", "modid:special_dish"
    ));
    
    @Deprecated
    public static final Set<String> ORE_BLACKLIST = new HashSet<>(Arrays.asList(
        // Comment removed: encoding was corrupted.
        // Example: "modid:creative_ore", "modid:debug_ore"
    ));
    
    @Deprecated
    public static final Set<String> FOOD_BLACKLIST = new HashSet<>(Arrays.asList(
        // Comment removed: encoding was corrupted.
        // Example: "minecraft:rotten_flesh", "minecraft:spider_eye"
    ));
    
    // Comment removed: encoding was corrupted.
    
    public static class OreQuests {
        public static final int SINGLE_MIN_ORES = 5;
        public static final int SINGLE_MAX_POOL_SIZE = 15;
        public static final int SINGLE_WEIGHT = 70;
        public static final String SINGLE_AMOUNT_RANGE = "10-100";
        
        public static final int COMPOSITE_MIN_ORES = 8;
        public static final int COMPOSITE_MAX_POOL_SIZE = 12;
        public static final int COMPOSITE_WEIGHT = 60;
        public static final String COMPOSITE_AMOUNT_RANGE = "15-80";
    }
    
    public static class FoodQuests {
        public static final int SINGLE_MIN_FOODS = 5;
        public static final int SINGLE_MAX_POOL_SIZE = 15;
        public static final int SINGLE_WEIGHT = 70;
        public static final String SINGLE_AMOUNT_RANGE = "5-50";
        
        public static final int COMPOSITE_MIN_FOODS = 6;
        public static final int COMPOSITE_MAX_POOL_SIZE = 12;
        public static final int COMPOSITE_WEIGHT = 60;
        public static final String COMPOSITE_AMOUNT_RANGE = "8-40";
    }
    
    // ==================== Quest labels ====================
    
    public static class Difficulty {
        public static final String EASY_LABEL = "Easy";
        public static final int EASY_COLOR = 0x55FF55;
        
        public static final String NORMAL_LABEL = "Normal";
        public static final int NORMAL_COLOR = 0xFFFF55;
        
        public static final String HARD_LABEL = "Hard";
        public static final int HARD_COLOR = 0xFF5555;
        
        public static final String DUNGEON_LABEL = "Dungeon";
        public static final int DUNGEON_COLOR = 0xFF55FF;
    }
    
    // ==================== Quest rewards ====================
    
    public static class Rewards {
        public static final int EASY_BASE_EXP = 70;
        public static final int NORMAL_BASE_EXP = 180;
        public static final int HARD_BASE_EXP = 380;
        public static final int DUNGEON_BASE_EXP = 650;
        
        public static final int EASY_GOLD = 50;
        public static final int NORMAL_GOLD = 150;
        public static final int HARD_GOLD = 300;
        public static final int DUNGEON_GOLD = 500;
    }
    
    // Comment removed: encoding was corrupted.
    
    public static class Weights {
        public static final int KILL_QUEST = 100;
        public static final int BASIC_COLLECT = 80;
        public static final int COMPOSITE_COLLECT = 60;
        public static final int EXPLORE = 50;
        public static final int DUNGEON_BASE = 30;
    }
    
    // Comment removed: encoding was corrupted.
    
    public static class Time {
        public static final int REFRESH_INTERVAL_TICKS = 72000;
        public static final long REFRESH_INTERVAL_MILLIS = 60L * 60L * 1000L;
        public static final long REFRESH_CHECK_BUFFER_MILLIS = 1000L; // 1 ??
        public static final int EXPIRY_TIME_TICKS = 72000;
    }
    
    // Comment removed: encoding was corrupted.
    
    public static class Admin {
        public static final int MIN_DAILY_QUESTS = 1;
        public static final int MAX_DAILY_QUESTS = 20;
        public static final int DEFAULT_DAILY_QUESTS = 10;
    }

        // Comment removed: encoding was corrupted.

        public static class DynamicPools {
        public static final int NETHER_UNLOCK_LEVEL = 20;
        public static final int END_UNLOCK_LEVEL = 40;
            public static final int RECENT_TARGET_HISTORY = 12;

            public static final int EASY_MAX_ANNOYANCE = 36;
            public static final int NORMAL_MAX_ANNOYANCE = 64;
            public static final int HARD_MAX_ANNOYANCE = 88;

            public static final int DEFAULT_KILL_ANNOYANCE = 12;
            public static final int DEFAULT_COLLECT_ANNOYANCE = 10;

            public static final Map<String, Integer> TARGET_ANNOYANCE_OVERRIDES = new HashMap<>(Map.ofEntries(
                Map.entry("minecraft:oak_log", 6),
                Map.entry("minecraft:spruce_log", 6),
                Map.entry("minecraft:birch_log", 6),
                Map.entry("minecraft:cobblestone", 6),
                Map.entry("minecraft:coal", 8),
                Map.entry("minecraft:raw_iron", 9),
                Map.entry("minecraft:iron_ingot", 10),
                Map.entry("minecraft:wheat", 7),
                Map.entry("minecraft:carrot", 7),
                Map.entry("minecraft:potato", 7),
                Map.entry("minecraft:bread", 8),
                Map.entry("minecraft:apple", 9),
                Map.entry("minecraft:leather", 11),
                Map.entry("minecraft:string", 9),
                Map.entry("minecraft:bone", 9),
                Map.entry("minecraft:gunpowder", 12),
                Map.entry("minecraft:rotten_flesh", 8),
                Map.entry("minecraft:arrow", 9),

                Map.entry("minecraft:zombie", 9),
                Map.entry("minecraft:skeleton", 10),
                Map.entry("minecraft:spider", 10),
                Map.entry("minecraft:creeper", 14),
                Map.entry("minecraft:slime", 13),
                Map.entry("minecraft:witch", 18),

                Map.entry("minecraft:quartz", 20),
                Map.entry("minecraft:glowstone_dust", 18),
                Map.entry("minecraft:magma_cream", 22),
                Map.entry("minecraft:blaze_rod", 27),
                Map.entry("minecraft:ghast_tear", 30),
                Map.entry("minecraft:nether_wart", 21),
                Map.entry("minecraft:gold_ingot", 16),
                Map.entry("minecraft:blackstone", 14),

                Map.entry("minecraft:blaze", 29),
                Map.entry("minecraft:wither_skeleton", 30),
                Map.entry("minecraft:piglin", 22),
                Map.entry("minecraft:zombified_piglin", 18),
                Map.entry("minecraft:magma_cube", 24),
                Map.entry("minecraft:ghast", 32),

                Map.entry("minecraft:ender_pearl", 24),
                Map.entry("minecraft:chorus_fruit", 21),
                Map.entry("minecraft:shulker_shell", 34),
                Map.entry("minecraft:enderman", 24),
                Map.entry("minecraft:shulker", 34)
            ));

        public static final List<String> OVERWORLD_COLLECT_ITEMS = List.of(
            "minecraft:oak_log", "minecraft:spruce_log", "minecraft:birch_log",
            "minecraft:cobblestone", "minecraft:coal", "minecraft:iron_ingot",
            "minecraft:raw_iron", "minecraft:wheat", "minecraft:carrot",
            "minecraft:potato", "minecraft:bread", "minecraft:apple",
            "minecraft:leather", "minecraft:string", "minecraft:bone",
            "minecraft:gunpowder", "minecraft:rotten_flesh", "minecraft:arrow"
        );

        public static final List<String> NETHER_COLLECT_ITEMS = List.of(
            "minecraft:quartz", "minecraft:glowstone_dust", "minecraft:magma_cream",
            "minecraft:blaze_rod", "minecraft:ghast_tear", "minecraft:nether_wart",
            "minecraft:gold_ingot", "minecraft:blackstone"
        );

        public static final List<String> END_COLLECT_ITEMS = List.of(
            "minecraft:ender_pearl", "minecraft:chorus_fruit", "minecraft:shulker_shell"
        );

        public static final List<String> OVERWORLD_KILL_ENTITIES = List.of(
            "minecraft:zombie", "minecraft:skeleton", "minecraft:spider",
            "minecraft:creeper", "minecraft:slime", "minecraft:witch"
        );

        public static final List<String> NETHER_KILL_ENTITIES = List.of(
            "minecraft:blaze", "minecraft:wither_skeleton", "minecraft:piglin",
            "minecraft:zombified_piglin", "minecraft:magma_cube", "minecraft:ghast"
        );

        public static final List<String> END_KILL_ENTITIES = List.of(
            "minecraft:enderman", "minecraft:shulker"
        );
        }
    
    // Comment removed: encoding was corrupted.
    
    public static boolean isBlacklisted(String itemId, Set<String> blacklist) {
        return blacklist.contains(itemId);
    }
    
    public static String getDifficultyLabel(boolean isDungeon, int weight) {
        if (isDungeon) {
            return Difficulty.DUNGEON_LABEL;
        }
        
        if (weight >= 80) {
            return Difficulty.EASY_LABEL;
        } else if (weight >= 50) {
            return Difficulty.NORMAL_LABEL;
        } else {
            return Difficulty.HARD_LABEL;
        }
    }
    
    public static int getDifficultyColor(boolean isDungeon, int weight) {
        if (isDungeon) {
            return Difficulty.DUNGEON_COLOR;
        }
        
        if (weight >= 80) {
            return Difficulty.EASY_COLOR;
        } else if (weight >= 50) {
            return Difficulty.NORMAL_COLOR;
        } else {
            return Difficulty.HARD_COLOR;
        }
    }
    
    public static int getBaseExperience(boolean isDungeon, int weight) {
        if (isDungeon) {
            return Rewards.DUNGEON_BASE_EXP;
        }
        
        if (weight >= 80) {
            return Rewards.EASY_BASE_EXP;
        } else if (weight >= 50) {
            return Rewards.NORMAL_BASE_EXP;
        } else {
            return Rewards.HARD_BASE_EXP;
        }
    }
    
    public static int getGoldReward(boolean isDungeon, int weight) {
        if (isDungeon) {
            return Rewards.DUNGEON_GOLD;
        }
        
        if (weight >= 80) {
            return Rewards.EASY_GOLD;
        } else if (weight >= 50) {
            return Rewards.NORMAL_GOLD;
        } else {
            return Rewards.HARD_GOLD;
        }
    }
}
