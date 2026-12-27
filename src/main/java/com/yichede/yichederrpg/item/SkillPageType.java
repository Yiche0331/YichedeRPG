package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.firearm.registry.FirearmItems;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

public enum SkillPageType {
    WARRIOR("warrior", PlayerClass.WARRIOR),
    ASSASSIN("assassin", PlayerClass.ASSASSIN),
    HUNTER("hunter", PlayerClass.HUNTER),
    SPIRIT_GUNNER("spirit_gunner", PlayerClass.SPIRIT_GUNNER),
    MAGE("mage", PlayerClass.MAGE),
    COMMON("common", PlayerClass.NONE);

    private final String id;
    private final PlayerClass playerClass;

    SkillPageType(String id, PlayerClass playerClass) {
        this.id = id;
        this.playerClass = playerClass;
    }

    public String id() {
        return id;
    }

    public PlayerClass playerClass() {
        return playerClass;
    }

    public DeferredItem<? extends Item> itemHolder() {
        return switch (this) {
            case WARRIOR -> ModItems.WARRIOR_SKILL_PAGE;
            case ASSASSIN -> ModItems.ASSASSIN_SKILL_PAGE;
            case HUNTER -> ModItems.HUNTER_SKILL_PAGE;
            case SPIRIT_GUNNER -> FirearmItems.SPIRIT_GUNNER_SKILL_PAGE;
            case MAGE -> ModItems.MAGE_SKILL_PAGE;
            case COMMON -> ModItems.COMMON_SKILL_PAGE;
        };
    }

    public Item item() {
        return itemHolder().get();
    }

    public static SkillPageType fromPlayerClass(PlayerClass playerClass) {
        if (playerClass == PlayerClass.SPIRIT_GUNNER) {
            return SPIRIT_GUNNER;
        }
        PlayerClass baseClass = playerClass == null ? PlayerClass.NONE : playerClass.baseClass();
        return switch (baseClass) {
            case WARRIOR -> WARRIOR;
            case ASSASSIN -> ASSASSIN;
            case HUNTER -> HUNTER;
            case SPIRIT_GUNNER -> SPIRIT_GUNNER;
            case MAGE -> MAGE;
            default -> COMMON;
        };
    }

    public static SkillPageType fromWeaponRequirement(SkillWeaponRequirementHelper.Requirement requirement) {
        return switch (requirement == null ? SkillWeaponRequirementHelper.Requirement.NONE : requirement) {
            case MELEE, ANY_WEAPON -> WARRIOR;
            case DAGGER -> ASSASSIN;
            case RANGED -> HUNTER;
            case FIREARM -> SPIRIT_GUNNER;
            case STAFF -> MAGE;
            case NONE -> COMMON;
        };
    }

    public static SkillPageType fromCurrentWeapon(Player player) {
        SkillWeaponRequirementHelper.Requirement requirement = SkillWeaponRequirementHelper.currentWeaponRequirement(player);
        SkillPageType type = fromWeaponRequirement(requirement);
        return type == WARRIOR && requirement == SkillWeaponRequirementHelper.Requirement.ANY_WEAPON
                ? COMMON
                : type;
    }

    public static SkillPageType fromId(String id) {
        if (id == null || id.isBlank()) {
            return COMMON;
        }
        for (SkillPageType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return COMMON;
    }
}
