package com.yichede.yichederrpg.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

public class RPGConfig {

    public static final ModConfigSpec SPEC;
    public static final RPGConfig INSTANCE;

    public final ModConfigSpec.IntValue maxPlayerLevel;
    public final ModConfigSpec.IntValue pointsPerLevel;
    public final ModConfigSpec.IntValue baseStrength;
    public final ModConfigSpec.IntValue baseAgility;
    public final ModConfigSpec.IntValue baseVitality;
    public final ModConfigSpec.IntValue baseIntelligence;
    public final ModConfigSpec.IntValue baseLuck;

    public final ModConfigSpec.DoubleValue healthBaseRegenPercent;
    public final ModConfigSpec.DoubleValue healthIdleBonusPercent;
    public final ModConfigSpec.DoubleValue manaBaseRegenPercent;
    public final ModConfigSpec.DoubleValue manaIdleBonusPercent;
    public final ModConfigSpec.DoubleValue staminaBaseRegenPercent;
    public final ModConfigSpec.DoubleValue staminaIdleBonusPercent;

    public final ModConfigSpec.DoubleValue evasionStaminaCost;
    public final ModConfigSpec.DoubleValue evasionCap;
    public final ModConfigSpec.DoubleValue passiveBlockChance;
    public final ModConfigSpec.DoubleValue passiveBlockReduction;

    public final ModConfigSpec.DoubleValue monsterDefenseReductionCap;

    public final ModConfigSpec.IntValue activeSkillSlots;
    public final ModConfigSpec.IntValue passiveSkillSlots;
    public final ModConfigSpec.DoubleValue gcdDuration;

    public final ModConfigSpec.IntValue maxRefineLevel;
    public final ModConfigSpec.IntValue safeRefineLevel;
    public final ModConfigSpec.DoubleValue refineStoneBaseChance;

    public final ModConfigSpec.IntValue teleportCooldown;
    public final ModConfigSpec.IntValue teleportDelay;

    public final ModConfigSpec.BooleanValue keepInventoryOnDeath;
    public final ModConfigSpec.BooleanValue disableEnchantXpCost;
    public final ModConfigSpec.IntValue enchantIronCost;
    public final ModConfigSpec.IntValue enchantGoldCost;
    public final ModConfigSpec.IntValue enchantDiamondCost;

    public final ModConfigSpec.IntValue xpDecayLevelGap;
    public final ModConfigSpec.DoubleValue xpDecayPerLevel;
    public final ModConfigSpec.DoubleValue xpMinExperienceMultiplier;

    public final ModConfigSpec.DoubleValue highTierAffixChance;
    public final ModConfigSpec.DoubleValue bonusPercentPerEquipLevel;
    public final ModConfigSpec.DoubleValue affixTierOverrideChance;
    public final ModConfigSpec.IntValue equipLevelPerRarity;

    public final ModConfigSpec.IntValue partyMaxMembers;
    public final ModConfigSpec.IntValue partyXpShareRange;
    public final ModConfigSpec.BooleanValue partyHudEnabled;
    public final ModConfigSpec.IntValue partyHudX;
    public final ModConfigSpec.IntValue partyHudY;

    public final ModConfigSpec.DoubleValue monsterMaxHealthCap;
    public final ModConfigSpec.BooleanValue enableExternalPickupAffixBridge;
    public final ModConfigSpec.DoubleValue legendaryRefineBonusChance;
    public final ModConfigSpec.ConfigValue<List<? extends String>> externalAccessoryEffectModWhitelist;
    public final ModConfigSpec.ConfigValue<List<? extends String>> externalEquipmentBridgeModWhitelist;

    public final ModConfigSpec.DoubleValue xpBaseExponent;
    public final ModConfigSpec.DoubleValue dungeonExpMultiplier;
    public final ModConfigSpec.DoubleValue globalExpPenalty;
    public final ModConfigSpec.DoubleValue loggingBonusBaseChance;
    public final ModConfigSpec.DoubleValue loggingBonusPerLevelChance;
    public final ModConfigSpec.DoubleValue loggingBonusMaxChance;
    public final ModConfigSpec.DoubleValue fishingBonusBaseChance;
    public final ModConfigSpec.DoubleValue fishingBonusPerLevelChance;
    public final ModConfigSpec.DoubleValue fishingBonusMaxChance;
    public final ModConfigSpec.DoubleValue miningBonusBaseChance;
    public final ModConfigSpec.DoubleValue miningBonusPerLevelChance;
    public final ModConfigSpec.DoubleValue miningBonusMaxChance;
    public final ModConfigSpec.DoubleValue farmingBonusBaseChance;
    public final ModConfigSpec.DoubleValue farmingBonusPerLevelChance;
    public final ModConfigSpec.DoubleValue farmingBonusMaxChance;
    public final ModConfigSpec.IntValue lifeSkillBonusCountLevelStep;
    public final ModConfigSpec.IntValue lifeSkillBonusCountMaxBonus;
    public final ModConfigSpec.BooleanValue enableStackSizeOverride;
    public final ModConfigSpec.IntValue defaultStackSize;
    public final ModConfigSpec.IntValue unstackableStackSize;
    public final ModConfigSpec.ConfigValue<List<? extends String>> externalRangedWeaponNamespaces;
    public final ModConfigSpec.ConfigValue<List<? extends String>> externalRangedWeaponKeywords;
    public final ModConfigSpec.ConfigValue<String> mobTargetOverlayMode;
    public final ModConfigSpec.BooleanValue mobTargetOverlayShowBackground;
    public final ModConfigSpec.IntValue mobTargetOverlayYOffset;
    public final ModConfigSpec.BooleanValue mobTargetOverlayCompatAutoOffset;
    public final ModConfigSpec.IntValue mobTargetOverlayCompatYOffset;
    public final ModConfigSpec.ConfigValue<List<? extends String>> mobTargetOverlayCompatModIds;
    public final ModConfigSpec.BooleanValue preventDeepUndergroundNaturalSpawns;
    public final ModConfigSpec.IntValue deepUndergroundSpawnMaxY;
    public final ModConfigSpec.IntValue deepUndergroundSpawnPlayerHorizontalRange;
    public final ModConfigSpec.IntValue deepUndergroundSpawnPlayerVerticalRange;
    public final ModConfigSpec.BooleanValue limitNaturalHostileSpawnsNearPlayers;
    public final ModConfigSpec.IntValue naturalHostileSpawnCapPerNearbyPlayer;
    public final ModConfigSpec.IntValue naturalHostileSpawnCapHorizontalRange;
    public final ModConfigSpec.IntValue naturalHostileSpawnCapVerticalRange;
    public final ModConfigSpec.BooleanValue preventDaylightSurfaceHostileSpawns;
    public final ModConfigSpec.BooleanValue enableMonsterNests;
    public final ModConfigSpec.IntValue nestSpawnCheckIntervalSeconds;
    public final ModConfigSpec.DoubleValue nestSpawnChance;
    public final ModConfigSpec.IntValue nestMaxActiveRifts;
    public final ModConfigSpec.IntValue nestSpawnMinDistance;
    public final ModConfigSpec.IntValue nestSpawnMaxDistance;
    public final ModConfigSpec.IntValue nestOuterGuardMin;
    public final ModConfigSpec.IntValue nestOuterGuardMax;
    public final ModConfigSpec.IntValue nestArenaSize;
    public final ModConfigSpec.IntValue nestClearMonsterMin;
    public final ModConfigSpec.IntValue nestClearMonsterMax;
    public final ModConfigSpec.IntValue nestClearCoreHealth;
    public final ModConfigSpec.IntValue nestSpawnerCoreHealth;
    public final ModConfigSpec.IntValue nestSpawnerWaveIntervalSeconds;
    public final ModConfigSpec.IntValue nestSpawnerWaveMonsterMin;
    public final ModConfigSpec.IntValue nestSpawnerWaveMonsterMax;
    public final ModConfigSpec.IntValue nestSpawnerMonsterCapBase;
    public final ModConfigSpec.IntValue nestSpawnerMonsterCapPerPlayer;
    public final ModConfigSpec.IntValue nestSpawnerMonsterCapMax;
    public final ModConfigSpec.IntValue nestRiftLifetimeSeconds;
    public final ModConfigSpec.IntValue nestArenaTimeoutSeconds;
    public final ModConfigSpec.BooleanValue hubRaidAnchorDamageEnabled;
    public final ModConfigSpec.IntValue hubRaidAnchorDamageCrackThresholdPercent;
    public final ModConfigSpec.DoubleValue hubRaidAnchorDamageChance;
    public final ModConfigSpec.IntValue hubRaidAnchorDamageCooldownSeconds;
    public final ModConfigSpec.IntValue hubRaidAnchorDamageMaxBreaksPerRaid;

    static {
        Pair<RPGConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(RPGConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
    }

    private RPGConfig(ModConfigSpec.Builder builder) {
        builder.comment("YiCheDe RPG System Configuration").push("general");

        builder.comment("Attribute settings").push("attributes");
        maxPlayerLevel = builder.comment("Current release supports life progression through level 500.")
                .defineInRange("maxPlayerLevel", 500, 500, 500);
        pointsPerLevel = builder.defineInRange("pointsPerLevel", 5, 1, 20);
        baseStrength = builder.defineInRange("baseStrength", 10, 1, 100);
        baseAgility = builder.defineInRange("baseAgility", 10, 1, 100);
        baseVitality = builder.defineInRange("baseVitality", 10, 1, 100);
        baseIntelligence = builder.defineInRange("baseIntelligence", 10, 1, 100);
        baseLuck = builder.defineInRange("baseLuck", 10, 1, 100);
        builder.pop();

        builder.comment("Regeneration settings").push("regeneration");
        healthBaseRegenPercent = builder.defineInRange("healthBaseRegenPercent", 1.0, 0.0, 100.0);
        healthIdleBonusPercent = builder.defineInRange("healthIdleBonusPercent", 5.0, 0.0, 100.0);
        manaBaseRegenPercent = builder.defineInRange("manaBaseRegenPercent", 2.0, 0.0, 100.0);
        manaIdleBonusPercent = builder.defineInRange("manaIdleBonusPercent", 5.0, 0.0, 100.0);
        staminaBaseRegenPercent = builder.defineInRange("staminaBaseRegenPercent", 5.0, 0.0, 100.0);
        staminaIdleBonusPercent = builder.defineInRange("staminaIdleBonusPercent", 10.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Combat settings").push("combat");
        evasionStaminaCost = builder.defineInRange("evasionStaminaCost", 10.0, 0.0, 100.0);
        evasionCap = builder.defineInRange("evasionCap", 70.0, 0.0, 100.0);
        passiveBlockChance = builder.defineInRange("passiveBlockChance", 25.0, 0.0, 100.0);
        passiveBlockReduction = builder.defineInRange("passiveBlockReduction", 50.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Defense settings").push("defense");
        monsterDefenseReductionCap = builder.defineInRange("monsterDefenseReductionCap", 65.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Skill settings").push("skills");
        activeSkillSlots = builder.defineInRange("activeSkillSlots", 4, 1, 10);
        passiveSkillSlots = builder.defineInRange("passiveSkillSlots", 3, 1, 10);
        gcdDuration = builder.defineInRange("gcdDuration", 0.5, 0.0, 5.0);
        builder.pop();

        builder.comment("Refine settings").push("refine");
        maxRefineLevel = builder.defineInRange("maxRefineLevel", 20, 1, 50);
        safeRefineLevel = builder.defineInRange("safeRefineLevel", 5, 0, 20);
        refineStoneBaseChance = builder.defineInRange("refineStoneBaseChance", 0.05, 0.0, 1.0);
        builder.pop();

        builder.comment("Teleport settings").push("teleport");
        teleportCooldown = builder.defineInRange("teleportCooldown", 1, 0, 300);
        teleportDelay = builder.defineInRange("teleportDelay", 1, 0, 10);
        builder.pop();

        builder.comment("Vanilla override settings").push("vanilla_overrides");
        keepInventoryOnDeath = builder.define("keepInventoryOnDeath", true);
        disableEnchantXpCost = builder.define("disableEnchantXpCost", true);
        enchantIronCost = builder.defineInRange("enchantIronCost", 3, 0, 64);
        enchantGoldCost = builder.defineInRange("enchantGoldCost", 2, 0, 64);
        enchantDiamondCost = builder.defineInRange("enchantDiamondCost", 1, 0, 64);
        builder.pop();

        builder.comment("Experience settings").push("experience");
        xpDecayLevelGap = builder.defineInRange("xpDecayLevelGap", 3, 0, 50);
        xpDecayPerLevel = builder.defineInRange("xpDecayPerLevel", 0.18, 0.0, 1.0);
        xpMinExperienceMultiplier = builder.defineInRange("xpMinExperienceMultiplier", 0.08, 0.0, 1.0);
        builder.pop();

        builder.comment("Affix settings").push("affixes");
        highTierAffixChance = builder.defineInRange("highTierAffixChance", 0.05, 0.0, 1.0);
        bonusPercentPerEquipLevel = builder.defineInRange("bonusPercentPerEquipLevel", 0.02, 0.0, 1.0);
        affixTierOverrideChance = builder.defineInRange("affixTierOverrideChance", 0.1, 0.0, 1.0);
        equipLevelPerRarity = builder.defineInRange("equipLevelPerRarity", 5, 1, 20);
        builder.pop();

        builder.comment("Party settings").push("party");
        partyMaxMembers = builder.comment("Maximum number of players in one party")
                .defineInRange("partyMaxMembers", 6, 2, 64);
        partyXpShareRange = builder.defineInRange("partyXpShareRange", 32, 4, 256);
        partyHudEnabled = builder.define("partyHudEnabled", true);
        partyHudX = builder.defineInRange("partyHudX", 142, 0, 4096);
        partyHudY = builder.defineInRange("partyHudY", 18, 0, 4096);
        builder.pop();

        monsterMaxHealthCap = builder.defineInRange("monsterMaxHealthCap", 2_000_000_000.0, 1024.0, Double.MAX_VALUE);

        builder.comment("External mod compatibility").push("compatibility");
        enableExternalPickupAffixBridge = builder.define("enableExternalPickupAffixBridge", true);
        legendaryRefineBonusChance = builder.defineInRange("legendaryRefineBonusChance", 0.05, 0.0, 1.0);
        externalAccessoryEffectModWhitelist = builder.defineListAllowEmpty("externalAccessoryEffectModWhitelist", List.of(), () -> "", value -> value instanceof String);
        externalEquipmentBridgeModWhitelist = builder.defineListAllowEmpty("externalEquipmentBridgeModWhitelist", List.of(), () -> "", value -> value instanceof String);
        builder.pop();

        builder.comment("Life skill bonuses").push("life_skills");
        loggingBonusBaseChance = builder.defineInRange("loggingBonusBaseChance", 0.05, 0.0, 1.0);
        loggingBonusPerLevelChance = builder.defineInRange("loggingBonusPerLevelChance", 0.002, 0.0, 1.0);
        loggingBonusMaxChance = builder.defineInRange("loggingBonusMaxChance", 0.35, 0.0, 1.0);
        fishingBonusBaseChance = builder.defineInRange("fishingBonusBaseChance", 0.05, 0.0, 1.0);
        fishingBonusPerLevelChance = builder.defineInRange("fishingBonusPerLevelChance", 0.002, 0.0, 1.0);
        fishingBonusMaxChance = builder.defineInRange("fishingBonusMaxChance", 0.35, 0.0, 1.0);
        miningBonusBaseChance = builder.defineInRange("miningBonusBaseChance", 0.05, 0.0, 1.0);
        miningBonusPerLevelChance = builder.defineInRange("miningBonusPerLevelChance", 0.002, 0.0, 1.0);
        miningBonusMaxChance = builder.defineInRange("miningBonusMaxChance", 0.35, 0.0, 1.0);
        farmingBonusBaseChance = builder.defineInRange("farmingBonusBaseChance", 0.05, 0.0, 1.0);
        farmingBonusPerLevelChance = builder.defineInRange("farmingBonusPerLevelChance", 0.002, 0.0, 1.0);
        farmingBonusMaxChance = builder.defineInRange("farmingBonusMaxChance", 0.35, 0.0, 1.0);
        lifeSkillBonusCountLevelStep = builder.defineInRange("lifeSkillBonusCountLevelStep", 20, 1, 100);
        lifeSkillBonusCountMaxBonus = builder.defineInRange("lifeSkillBonusCountMaxBonus", 3, 0, 64);
        builder.pop();

        builder.comment("Advanced experience settings").push("experience_advanced");
        xpBaseExponent = builder.comment("Monster XP exponent; independent of the player level-up curve.")
                .defineInRange("monsterXpExponent", 1.35, 0.0, 10.0);
        dungeonExpMultiplier = builder.defineInRange("dungeonExpMultiplier", 1.15, 0.0, 100.0);
        globalExpPenalty = builder.comment("Global multiplier for mod combat, quest, dungeon and cultivation rewards. Zero disables rewards; commands, vanilla orbs and breakthrough carry are excluded.")
                .defineInRange("globalExpPenalty", 1.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Stack size compatibility").push("stack_size");
        enableStackSizeOverride = builder.define("enableStackSizeOverride", false);
        defaultStackSize = builder.defineInRange("defaultStackSize", 64, 1, 99);
        unstackableStackSize = builder.defineInRange("unstackableStackSize", 1, 1, 99);
        builder.pop();

        builder.comment("External ranged weapon compatibility").push("ranged_weapons");
        externalRangedWeaponNamespaces = builder.defineListAllowEmpty("externalRangedWeaponNamespaces", List.of(), () -> "", value -> value instanceof String);
        externalRangedWeaponKeywords = builder.defineListAllowEmpty("externalRangedWeaponKeywords", List.of("bow", "crossbow", "gun", "rifle"), () -> "", value -> value instanceof String);
        builder.pop();

        builder.comment("Client target overlay compatibility. mode: top, crosshair, off").push("target_overlay");
        mobTargetOverlayMode = builder.define("mobTargetOverlayMode", "top", value -> {
            if (!(value instanceof String mode)) return false;
            String normalized = mode.trim().toLowerCase();
            return normalized.equals("top") || normalized.equals("crosshair") || normalized.equals("off");
        });
        mobTargetOverlayShowBackground = builder.define("mobTargetOverlayShowBackground", true);
        mobTargetOverlayYOffset = builder.defineInRange("mobTargetOverlayYOffset", 0, -200, 300);
        mobTargetOverlayCompatAutoOffset = builder.define("mobTargetOverlayCompatAutoOffset", true);
        mobTargetOverlayCompatYOffset = builder.defineInRange("mobTargetOverlayCompatYOffset", 36, 0, 160);
        mobTargetOverlayCompatModIds = builder.defineListAllowEmpty(
                "mobTargetOverlayCompatModIds",
                List.of("cobblemon", "jade", "wthit", "theoneprobe", "neat", "torohealth", "healthoverlay"),
                () -> "",
                value -> value instanceof String
        );
        builder.pop();

        builder.comment("Natural hostile mob spawn limiter for unseen deep underground areas. Overworld natural spawns only.").push("monster_spawning");
        preventDeepUndergroundNaturalSpawns = builder.define("preventDeepUndergroundNaturalSpawns", true);
        deepUndergroundSpawnMaxY = builder.defineInRange("deepUndergroundSpawnMaxY", 50, -64, 320);
        deepUndergroundSpawnPlayerHorizontalRange = builder.defineInRange("deepUndergroundSpawnPlayerHorizontalRange", 96, 16, 256);
        deepUndergroundSpawnPlayerVerticalRange = builder.defineInRange("deepUndergroundSpawnPlayerVerticalRange", 12, 4, 96);
        limitNaturalHostileSpawnsNearPlayers = builder.define("limitNaturalHostileSpawnsNearPlayers", true);
        naturalHostileSpawnCapPerNearbyPlayer = builder.defineInRange("naturalHostileSpawnCapPerNearbyPlayer", 12, 1, 128);
        naturalHostileSpawnCapHorizontalRange = builder.defineInRange("naturalHostileSpawnCapHorizontalRange", 64, 16, 256);
        naturalHostileSpawnCapVerticalRange = builder.defineInRange("naturalHostileSpawnCapVerticalRange", 48, 8, 256);
        preventDaylightSurfaceHostileSpawns = builder.define("preventDaylightSurfaceHostileSpawns", true);
        builder.pop();

        builder.comment("Overworld monster nest rift events. Rifts spawn near players, unlock after guards are cleared, and lead to a bedrock arena.").push("monster_nests");
        enableMonsterNests = builder.define("enableMonsterNests", true);
        nestSpawnCheckIntervalSeconds = builder.defineInRange("spawnCheckIntervalSeconds", 180, 10, 3600);
        nestSpawnChance = builder.defineInRange("spawnChancePerCheck", 0.18, 0.0, 1.0);
        nestMaxActiveRifts = builder.defineInRange("maxActiveRifts", 3, 0, 32);
        nestSpawnMinDistance = builder.defineInRange("spawnMinDistance", 80, 24, 512);
        nestSpawnMaxDistance = builder.defineInRange("spawnMaxDistance", 180, 32, 1024);
        nestOuterGuardMin = builder.defineInRange("outerGuardMin", 6, 0, 64);
        nestOuterGuardMax = builder.defineInRange("outerGuardMax", 12, 0, 128);
        nestArenaSize = builder.defineInRange("arenaSize", 36, 18, 96);
        nestClearMonsterMin = builder.defineInRange("clearTypeMonsterMin", 12, 1, 128);
        nestClearMonsterMax = builder.defineInRange("clearTypeMonsterMax", 30, 1, 256);
        nestClearCoreHealth = builder.defineInRange("clearTypeCoreHealth", 10, 1, 1000);
        nestSpawnerCoreHealth = builder.defineInRange("spawnerTypeCoreHealth", 30, 1, 1000);
        nestSpawnerWaveIntervalSeconds = builder.defineInRange("spawnerTypeWaveIntervalSeconds", 5, 1, 300);
        nestSpawnerWaveMonsterMin = builder.defineInRange("spawnerTypeWaveMonsterMin", 6, 1, 128);
        nestSpawnerWaveMonsterMax = builder.defineInRange("spawnerTypeWaveMonsterMax", 10, 1, 256);
        nestSpawnerMonsterCapBase = builder.defineInRange("spawnerTypeMonsterCapBase", 20, 1, 512);
        nestSpawnerMonsterCapPerPlayer = builder.defineInRange("spawnerTypeMonsterCapPerPlayer", 4, 0, 128);
        nestSpawnerMonsterCapMax = builder.defineInRange("spawnerTypeMonsterCapMax", 40, 1, 1024);
        nestRiftLifetimeSeconds = builder.defineInRange("riftLifetimeSeconds", 1800, 60, 86400);
        nestArenaTimeoutSeconds = builder.defineInRange("arenaTimeoutSeconds", 1200, 60, 86400);
        builder.pop();

        builder.comment("Hub raid defense settings. Barrier anchors can be damaged only when the shield is heavily cracked.").push("hub_raid");
        hubRaidAnchorDamageEnabled = builder.define("anchorDamageEnabled", true);
        hubRaidAnchorDamageCrackThresholdPercent = builder.defineInRange("anchorDamageCrackThresholdPercent", 45, 0, 100);
        hubRaidAnchorDamageChance = builder.defineInRange("anchorDamageChance", 0.18, 0.0, 1.0);
        hubRaidAnchorDamageCooldownSeconds = builder.defineInRange("anchorDamageCooldownSeconds", 45, 1, 3600);
        hubRaidAnchorDamageMaxBreaksPerRaid = builder.defineInRange("anchorDamageMaxBreaksPerRaid", 2, 0, 64);
        builder.pop();

        builder.pop();
    }
}
