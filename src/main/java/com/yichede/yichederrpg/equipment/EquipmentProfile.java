package com.yichede.yichederrpg.equipment;

import java.util.Optional;

public enum EquipmentProfile {
    HEAVY_MELEE("heavy_melee", EquipmentAffinity.MELEE, EquipmentAffinity.GUARDIAN),
    LIGHT_STABBING("light_stabbing", EquipmentAffinity.STABBING, EquipmentAffinity.MELEE),
    LEATHER_SHOOTING("leather_shooting", EquipmentAffinity.SHOOTING, EquipmentAffinity.LUCK),
    TACTICAL_FIREARM("tactical_firearm", EquipmentAffinity.FIREARM, EquipmentAffinity.LUCK),
    ARCANE_ROBE("arcane_robe", EquipmentAffinity.ARCANE, null),
    GUARDIAN_PLATE("guardian_plate", EquipmentAffinity.GUARDIAN, EquipmentAffinity.MELEE),
    LUCK_GEAR("luck_gear", EquipmentAffinity.LUCK, null),
    MELEE_WEAPON("melee_weapon", EquipmentAffinity.MELEE, null),
    STABBING_WEAPON("stabbing_weapon", EquipmentAffinity.STABBING, EquipmentAffinity.MELEE),
    SHOOTING_WEAPON("shooting_weapon", EquipmentAffinity.SHOOTING, null),
    FIREARM_WEAPON("firearm_weapon", EquipmentAffinity.FIREARM, null),
    ARCANE_FOCUS("arcane_focus", EquipmentAffinity.ARCANE, null),
    GUARDIAN_SHIELD("guardian_shield", EquipmentAffinity.GUARDIAN, null),
    UTILITY_TOOL("utility_tool", EquipmentAffinity.SUPPORT, EquipmentAffinity.LUCK);

    private final String id;
    private final EquipmentAffinity primaryAffinity;
    private final EquipmentAffinity secondaryAffinity;

    EquipmentProfile(String id, EquipmentAffinity primaryAffinity, EquipmentAffinity secondaryAffinity) {
        this.id = id;
        this.primaryAffinity = primaryAffinity;
        this.secondaryAffinity = secondaryAffinity;
    }

    public String id() {
        return id;
    }

    public EquipmentAffinity primaryAffinity() {
        return primaryAffinity;
    }

    public EquipmentAffinity secondaryAffinity() {
        return secondaryAffinity;
    }

    public String translationKey() {
        return "equipment_profile.yichederrpg." + id;
    }

    public static Optional<EquipmentProfile> fromId(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        for (EquipmentProfile profile : values()) {
            if (profile.id.equalsIgnoreCase(id)) {
                return Optional.of(profile);
            }
        }
        return Optional.empty();
    }
}
