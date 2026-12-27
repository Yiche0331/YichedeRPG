package com.yichede.yichederrpg.equipment;

import java.util.Optional;

public enum EquipmentAffinity {
    MELEE("melee"),
    STABBING("stabbing"),
    SHOOTING("shooting"),
    FIREARM("firearm"),
    ARCANE("arcane"),
    GUARDIAN("guardian"),
    SUPPORT("support"),
    LUCK("luck");

    private final String id;

    EquipmentAffinity(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<EquipmentAffinity> fromId(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        for (EquipmentAffinity affinity : values()) {
            if (affinity.id.equalsIgnoreCase(id)) {
                return Optional.of(affinity);
            }
        }
        return Optional.empty();
    }
}
