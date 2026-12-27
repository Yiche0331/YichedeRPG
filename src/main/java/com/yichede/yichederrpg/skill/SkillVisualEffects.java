package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class SkillVisualEffects {
    public static final int FIREBALL_CAST = 1;
    public static final int FIREBALL_FIZZLE = 2;
    public static final int FIREBALL_EXPLODE = 3;
    public static final int FROST_CAST = 4;
    public static final int FROST_FIZZLE = 5;
    public static final int FROST_HIT = 6;
    public static final int METEOR_CAST = 7;
    public static final int METEOR_WARNING = 8;
    public static final int METEOR_ENTRY = 9;
    public static final int METEOR_RIFT = 10;
    public static final int METEOR_STEAM = 11;
    public static final int METEOR_IMPACT = 12;
    public static final int METEOR_IMPACT_DAMPENED = 13;
    public static final int BLIZZARD_CAST = 14;
    public static final int BLIZZARD_WARNING = 15;
    public static final int BLIZZARD_FIELD = 16;
    public static final int BLIZZARD_CHILL = 17;
    public static final int TORNADO_SPAWN = 18;
    public static final int TORNADO_FIELD = 19;
    public static final int TORNADO_IMMUNE = 20;
    public static final int LIGHTNING_CAST = 21;
    public static final int LIGHTNING_WARNING = 22;
    public static final int LIGHTNING_STRIKE = 23;
    public static final int LIGHTNING_ARC = 24;
    public static final int THUNDER_CAST = 25;
    public static final int THUNDER_WARNING = 26;
    public static final int THUNDER_FIELD = 27;
    public static final int THUNDER_HIT = 28;
    public static final int EARTH_WARNING = 29;
    public static final int EARTH_BURST = 30;
    public static final int EARTH_IMMUNE = 31;
    public static final int FROZEN_BURST = 32;
    public static final int FROZEN_SHELL = 33;
    public static final int FROZEN_BREAK = 34;
    public static final int FROZEN_IMMUNE = 35;
    public static final int GENERIC_CRIT_HIT = 36;
    public static final int GENERIC_SWEEP_HIT = 37;
    public static final int GENERIC_DAMAGE_HIT = 38;
    public static final int GENERIC_SMOKE_HIT = 39;
    public static final int GENERIC_ENCHANT_HIT = 40;
    public static final int GENERIC_FIRE_HIT = 41;
    public static final int GENERIC_SOUL_HIT = 42;
    public static final int GENERIC_HEAL = 43;
    public static final int GENERIC_CLOUD_SELF = 44;
    public static final int GENERIC_GUARD_SELF = 45;
    public static final int GENERIC_TOTEM_SELF = 46;
    public static final int ASSASSIN_MARK = 47;
    public static final int SHADOW_STEP = 48;
    public static final int SMOKE_BOMB = 49;
    public static final int BATTLE_CRY = 50;
    public static final int WARRIOR_LINE = 51;
    public static final int GROUND_CLEAVE_IMPACT = 52;
    public static final int SUNDER_HIT = 53;
    public static final int SONIC_TRAIL = 54;
    public static final int SONIC_HIT = 55;
    public static final int EXPLOSIVE_IMPACT = 56;
    public static final int THUNDER_CHAIN_HIT = 57;
    public static final int THUNDER_CHAIN_ARC = 58;
    public static final int FROST_AURA = 59;
    public static final int MANA_DRAIN = 60;
    public static final int ARMOR_BREAK = 61;
    public static final int BLADE_STORM_HIT = 62;
    public static final int CHARGE_TRAIL = 63;
    public static final int MONSTER_BRUTE_AURA = 64;
    public static final int MONSTER_VOID_AURA = 65;
    public static final int MONSTER_STORM_AURA = 66;
    public static final int MONSTER_FROST_AURA = 67;
    public static final int MONSTER_BRUTE_WARNING = 68;
    public static final int MONSTER_VOID_WARNING = 69;
    public static final int MONSTER_STORM_WARNING = 70;
    public static final int MONSTER_FROST_WARNING = 71;
    public static final int MONSTER_BRUTE_IMPACT = 72;
    public static final int MONSTER_VOID_IMPACT = 73;
    public static final int MONSTER_STORM_IMPACT = 74;
    public static final int MONSTER_FROST_IMPACT = 75;
    public static final int MONSTER_SPAWN = 76;
    public static final int MONSTER_DEATH = 77;
    public static final int MONSTER_ENRAGE = 78;
    public static final int MUMMY_POISON_HIT = 79;
    public static final int MUMMY_CAPTAIN_BANDAGE_THROW = 80;
    public static final int MUMMY_CAPTAIN_BANDAGE_HIT = 81;
    public static final int MIGHTY_STRIKE_IMPACT = 82;
    public static final int HUNTER_ARROW_RAIN = 83;
    public static final int HUNTER_CHARGED_SHOT_TRAIL = 84;
    public static final int HUNTER_CHARGED_SHOT_HIT = 85;
    public static final int HUNTER_BINDING_TRAP = 86;
    public static final int HUNTER_RETREAT_ROLL = 87;
    public static final int NOVICE_COURAGE_SLASH = 88;
    public static final int NOVICE_GROUND_STOMP = 89;
    public static final int NOVICE_STONE_THROW_TRAIL = 90;
    public static final int NOVICE_STONE_THROW_HIT = 91;
    public static final int ALCHEMY_TRIBULATION_WARNING = 92;
    public static final int ALCHEMY_TRIBULATION_STRIKE = 93;
    public static final int ALCHEMY_TRIBULATION_SCATTER = 94;
    public static final int ALCHEMY_TRIBULATION_SUCCESS = 95;
    public static final int ALCHEMY_TRIBULATION_FAIL = 96;
    public static final int ALCHEMY_FURNACE_DAMAGE = 97;
    public static final int DUNGEON_EVENT_MARKER = 98;
    public static final int SWORD_FLIGHT_CAST = 99;
    public static final int MANA_BOLT_TRAIL = 100;
    public static final int MANA_BOLT_HIT = 101;
    public static final int TRACKING_SHOT_TRAIL = 102;
    public static final int TRACKING_SHOT_LOCK = 103;
    public static final int JUMP_SLASH_LEAP = 104;
    public static final int JUMP_SLASH_IMPACT = 105;
    public static final int HUNTER_CHARGED_SHOT_CHARGE = 106;
    public static final int SPIRIT_GUNNER_BULLET_TRAIL = 107;
    public static final int SPIRIT_GUNNER_MUZZLE_FAN = 108;
    public static final int SPIRIT_GUNNER_FALLING_ROUND = 109;
    public static final int SPIRIT_GUNNER_STARTRAIL_FIELD = 110;
    public static final int SPIRIT_GUNNER_GRENADE_BLAST = 111;
    public static final int SPIRIT_GUNNER_BULLET_HIT = 112;
    public static final int SPIRIT_GUNNER_JUDGMENT_ARRAY = 113;
    public static final int SPIRIT_GUNNER_POINT_BLANK_BLAST = 114;
    public static final int SPIRIT_GUNNER_RICOCHET_TRAIL = 115;
    public static final int ELEMENT_WINGS_WIND_CAST = 116;
    public static final int ELEMENT_WINGS_SPIRIT_CAST = 117;
    public static final int ELEMENT_WINGS_SHADOW_CAST = 118;
    public static final int ELEMENT_WINGS_THUNDER_CAST = 119;
    public static final int THORNS_REFLECT = 120;
    public static final int BERSERK_SURGE = 121;
    public static final int BATTLE_FOCUS_STACK = 122;
    public static final int COMBO_MASTER_STACK = 123;
    public static final int PRECISION_SHOT_TRIGGER = 124;
    public static final int PIERCING_SHOT_TRIGGER = 125;
    public static final int STEADY_GRIP_STABILIZE = 126;
    public static final int SPIRIT_ROUND_EMPOWER = 127;
    public static final int OVERCHARGED_SHOT_READY = 128;
    public static final int OVERCHARGED_SHOT_RELEASE = 129;
    public static final int HEAVEN_SPLITTER = 130;
    public static final int GUARDIAN_OATH = 131;
    public static final int RADIANT_SWORD_DOMAIN = 132;
    public static final int TITAN_BREAKER = 133;
    public static final int VOID_CHAIN_SLASH = 134;
    public static final int SHADOW_LOTUS = 135;
    public static final int NIGHTFALL_EXECUTION = 136;
    public static final int GALE_PIERCER = 137;
    public static final int STORM_ARROW_VOLLEY = 138;
    public static final int FALCON_FOCUS = 139;
    public static final int ARCANE_LANCE = 140;
    public static final int GRAVITY_WELL = 141;
    public static final int MANA_BARRIER = 142;
    public static final int GENERIC_HOLY_HIT = 143;
    public static final int LIFE_STEAL_DRAIN = 144;
    public static final int HEALTH_REGEN_TICK = 145;
    public static final int HEAL_PULSE = 146;
    public static final int POISON_TOUCH_VENOM = 147;
    public static final int BLEEDING_CUT_WOUND = 148;
    public static final int EXECUTION_MARK = 149;
    public static final int EXECUTE_SLASH_FINISHER = 150;
    public static final int WHIRLWIND_SLASH_RING = 151;
    public static final int IRONWALL_STANCE_AURA = 152;
    public static final int FLIGHT_FLOW = 153;
    public static final int BERSERKER_SOUL_SURGE = 154;
    public static final int MANA_SHIELD_ABSORB = 155;
    public static final int STAFF_MAGIC_CIRCLE = 156;
    public static final int GALE_PIERCER_CYCLONE = 157;
    public static final int STARBURST_STREAM_SLASH = 158;
    public static final int STARBURST_STREAM_FINISHER = 159;
    public static final int STARBURST_STREAM_STEP = 160;
    public static final int RIFT_WEAPON_SIGNATURE = 161;

    private static final double DEFAULT_RANGE = 96.0D;

    private SkillVisualEffects() {
    }

    public static void play(ServerLevel level, int effectType, Vec3 pos, double radius) {
        play(level, effectType, pos, Vec3.ZERO, radius, 1.0F, 0);
    }

    public static void play(ServerLevel level, int effectType, Vec3 pos, double radius, float scale, int durationTicks) {
        play(level, effectType, pos, Vec3.ZERO, radius, scale, durationTicks);
    }

    public static void playLine(ServerLevel level, int effectType, Vec3 from, Vec3 to, double radius) {
        play(level, effectType, from, to, radius, 1.0F, 0);
    }

    public static void play(ServerLevel level, int effectType, Vec3 pos, Vec3 target,
                            double radius, float scale, int durationTicks) {
        double range = Math.max(DEFAULT_RANGE, Math.max(16.0D, radius * 16.0D));
        SkillVisualEffectPacket packet = new SkillVisualEffectPacket(
                effectType,
                pos.x,
                pos.y,
                pos.z,
                target.x,
                target.y,
                target.z,
                (float) radius,
                scale,
                durationTicks
        );
        RpgNetworkBridge.sendToNearby(level, pos, range, packet);
    }
}
