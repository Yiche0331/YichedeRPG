package com.yichede.yichederrpg.api.equipment;

public enum EquipmentType {
    SWORD("劍"),
    AXE("斧"),
    PICKAXE("鎬"),
    SHOVEL("鏟"),
    HOE("鋤"),
    BOW("弓"),
    CROSSBOW("弩"),
    FIREARM("靈槍"),
    TRIDENT("三叉戟"),
    MACE("錘"),

    HELMET("頭盔"),
    CHESTPLATE("胸甲"),
    LEGGINGS("護腿"),
    BOOTS("靴子"),

    SHIELD("盾"),
    TOOL("工具"),
    RANGED("遠程武器"),
    MELEE("近戰武器"),
    ARMOR("防具"),
    OTHER("其他");

    private final String displayName;

    EquipmentType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isWeapon() {
        return this == SWORD || this == AXE || this == BOW || this == CROSSBOW ||
                this == FIREARM || this == TRIDENT || this == MACE || this == MELEE || this == RANGED;
    }

    public boolean isArmor() {
        return this == HELMET || this == CHESTPLATE || this == LEGGINGS ||
                this == BOOTS || this == ARMOR;
    }

    public boolean isTool() {
        return this == PICKAXE || this == SHOVEL || this == HOE || this == TOOL;
    }
}
