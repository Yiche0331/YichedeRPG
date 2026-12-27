package com.yichede.yichederrpg.job;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;

public enum PlayerClass {
    NONE("", "", ""),
    APPRENTICE_WARRIOR("apprentice_warrior", "warrior_instructor", "class.yichederrpg.apprentice_warrior"),
    APPRENTICE_ASSASSIN("apprentice_assassin", "assassin_instructor", "class.yichederrpg.apprentice_assassin"),
    APPRENTICE_HUNTER("apprentice_hunter", "hunter_instructor", "class.yichederrpg.apprentice_hunter"),
    APPRENTICE_MAGE("apprentice_mage", "mage_instructor", "class.yichederrpg.apprentice_mage"),
    WARRIOR("warrior", "warrior_instructor", "class.yichederrpg.warrior"),
    ASSASSIN("assassin", "assassin_instructor", "class.yichederrpg.assassin"),
    HUNTER("hunter", "hunter_instructor", "class.yichederrpg.hunter"),
    SPIRIT_GUNNER("spirit_gunner", "spirit_gunner_instructor", "class.yichederrpg.spirit_gunner"),
    MAGE("mage", "mage_instructor", "class.yichederrpg.mage"),
    SWORD_GUARD("sword_guard", "warrior_instructor", "class.yichederrpg.sword_guard"),
    SHADOW_BLADE("shadow_blade", "assassin_instructor", "class.yichederrpg.shadow_blade"),
    RANGER("ranger", "hunter_instructor", "class.yichederrpg.ranger"),
    SPIRIT_BULLET_EXPERT("spirit_bullet_expert", "spirit_gunner_instructor", "class.yichederrpg.spirit_bullet_expert"),
    ARCANIST("arcanist", "mage_instructor", "class.yichederrpg.arcanist"),
    SWORD_SAINT("sword_saint", "warrior_instructor", "class.yichederrpg.sword_saint"),
    SHADOW_DANCER("shadow_dancer", "assassin_instructor", "class.yichederrpg.shadow_dancer"),
    WIND_MARKSMAN("wind_marksman", "hunter_instructor", "class.yichederrpg.wind_marksman"),
    SPIRIT_GUN_JUDICATOR("spirit_gun_judicator", "spirit_gunner_instructor", "class.yichederrpg.spirit_gun_judicator"),
    ARCHMAGE("archmage", "mage_instructor", "class.yichederrpg.archmage");

    public static final Codec<PlayerClass> CODEC = Codec.STRING.xmap(PlayerClass::fromId, PlayerClass::id);

    private final String id;
    private final String instructorNpcType;
    private final String translationKey;

    PlayerClass(String id, String instructorNpcType, String translationKey) {
        this.id = id;
        this.instructorNpcType = instructorNpcType;
        this.translationKey = translationKey;
    }

    public String id() {
        return id;
    }

    public String instructorNpcType() {
        return instructorNpcType;
    }

    public Component displayName() {
        return this == NONE ? Component.translatable("class.yichederrpg.none") : Component.translatable(translationKey);
    }

    public boolean isApprentice() {
        return switch (this) {
            case APPRENTICE_WARRIOR, APPRENTICE_ASSASSIN, APPRENTICE_HUNTER, APPRENTICE_MAGE -> true;
            default -> false;
        };
    }

    public boolean isFirstJob() {
        return switch (this) {
            case WARRIOR, ASSASSIN, HUNTER, SPIRIT_GUNNER, MAGE -> true;
            default -> false;
        };
    }

    public boolean isSecondJob() {
        return switch (this) {
            case SWORD_GUARD, SHADOW_BLADE, RANGER, SPIRIT_BULLET_EXPERT, ARCANIST -> true;
            default -> false;
        };
    }

    public boolean isThirdJob() {
        return switch (this) {
            case SWORD_SAINT, SHADOW_DANCER, WIND_MARKSMAN, SPIRIT_GUN_JUDICATOR, ARCHMAGE -> true;
            default -> false;
        };
    }

    public int tier() {
        if (isThirdJob()) {
            return 3;
        }
        if (isSecondJob()) {
            return 2;
        }
        return isFirstJob() ? 1 : 0;
    }

    public int minimumAccumulatedGrowthLevel() {
        if (isThirdJob()) {
            return 300;
        }
        if (isSecondJob()) {
            return 200;
        }
        return isFirstJob() ? 100 : 0;
    }

    public PlayerClass baseClass() {
        return switch (this) {
            case APPRENTICE_WARRIOR -> WARRIOR;
            case APPRENTICE_ASSASSIN -> ASSASSIN;
            case APPRENTICE_HUNTER -> HUNTER;
            case APPRENTICE_MAGE -> MAGE;
            case SWORD_GUARD -> WARRIOR;
            case SHADOW_BLADE -> ASSASSIN;
            case RANGER -> HUNTER;
            case SPIRIT_BULLET_EXPERT -> SPIRIT_GUNNER;
            case ARCANIST -> MAGE;
            case SWORD_SAINT -> WARRIOR;
            case SHADOW_DANCER -> ASSASSIN;
            case WIND_MARKSMAN -> HUNTER;
            case SPIRIT_GUN_JUDICATOR -> SPIRIT_GUNNER;
            case ARCHMAGE -> MAGE;
            default -> this;
        };
    }

    public PlayerClass apprenticeClass() {
        return switch (baseClass()) {
            case WARRIOR -> APPRENTICE_WARRIOR;
            case ASSASSIN -> APPRENTICE_ASSASSIN;
            case HUNTER -> APPRENTICE_HUNTER;
            case SPIRIT_GUNNER -> APPRENTICE_HUNTER;
            case MAGE -> APPRENTICE_MAGE;
            default -> this;
        };
    }

    public PlayerClass secondJobClass() {
        return switch (baseClass()) {
            case WARRIOR -> SWORD_GUARD;
            case ASSASSIN -> SHADOW_BLADE;
            case HUNTER -> RANGER;
            case SPIRIT_GUNNER -> SPIRIT_BULLET_EXPERT;
            case MAGE -> ARCANIST;
            default -> NONE;
        };
    }

    public PlayerClass thirdJobClass() {
        return switch (baseClass()) {
            case WARRIOR -> SWORD_SAINT;
            case ASSASSIN -> SHADOW_DANCER;
            case HUNTER -> WIND_MARKSMAN;
            case SPIRIT_GUNNER -> SPIRIT_GUN_JUDICATOR;
            case MAGE -> ARCHMAGE;
            default -> NONE;
        };
    }

    public boolean sameClassFamily(PlayerClass other) {
        if (other == null) {
            return false;
        }
        if (this == APPRENTICE_HUNTER) {
            return other == HUNTER || other == SPIRIT_GUNNER || other == APPRENTICE_HUNTER;
        }
        if (other == APPRENTICE_HUNTER) {
            return this == HUNTER || this == SPIRIT_GUNNER || this == APPRENTICE_HUNTER;
        }
        PlayerClass base = baseClass();
        return base != NONE && base == other.baseClass();
    }

    public static PlayerClass fromId(String id) {
        if (id == null || id.isBlank()) {
            return NONE;
        }
        for (PlayerClass playerClass : values()) {
            if (playerClass.id.equals(id)) {
                return playerClass;
            }
        }
        return NONE;
    }

    public static PlayerClass fromInstructorNpcType(String npcType) {
        if (npcType == null || npcType.isBlank()) {
            return NONE;
        }
        for (PlayerClass playerClass : values()) {
            if (playerClass.isFirstJob() && playerClass.instructorNpcType.equals(npcType)) {
                return playerClass;
            }
        }
        return NONE;
    }
}
