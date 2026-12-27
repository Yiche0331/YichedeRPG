package com.yichede.yichederrpg.accessory;

import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public final class SpaceRingMenuSlots {
    public static final int COLUMNS = 9;
    public static final int ROWS = 4;
    public static final int SLOT_SIZE = 18;
    public static final int PANEL_WIDTH = COLUMNS * SLOT_SIZE + 12;
    public static final int PANEL_HEIGHT = ROWS * SLOT_SIZE + 28;

    public static final int DEFAULT_START_X = 178;
    public static final int DEFAULT_START_Y = 84;

    private SpaceRingMenuSlots() {
    }

    public static List<InventorySpaceRingSlot> create(Player player, int startX, int startY) {
        SpaceRingInventory inventory = new SpaceRingInventory(player);
        List<InventorySpaceRingSlot> slots = new ArrayList<>(inventory.getContainerSize());
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            slots.add(new InventorySpaceRingSlot(inventory, i, startX, startY));
        }
        return slots;
    }
}
