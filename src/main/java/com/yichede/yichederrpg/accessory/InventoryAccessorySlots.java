package com.yichede.yichederrpg.accessory;

public final class InventoryAccessorySlots {

    public static final int SLOT_X = 77;
    public static final int LANTERN_Y = 8;
    public static final int NECKLACE_Y = 26;
    public static final int RING_Y = 44;

    private InventoryAccessorySlots() {
    }

    public static int yForSlot(int slot) {
        return switch (slot) {
            case AccessoryContainer.SLOT_LANTERN -> LANTERN_Y;
            case AccessoryContainer.SLOT_NECKLACE -> NECKLACE_Y;
            case AccessoryContainer.SLOT_RING -> RING_Y;
            default -> LANTERN_Y;
        };
    }

    public static int xForSlot(int slot) {
        return SLOT_X;
    }
}
