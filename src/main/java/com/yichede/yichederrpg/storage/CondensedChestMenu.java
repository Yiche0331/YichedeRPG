package com.yichede.yichederrpg.storage;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class CondensedChestMenu extends AbstractContainerMenu {
    public static final int MAX_CONTAINER_SLOTS = StorageChestTier.JIEZI.slots() * 2;
    private static final int MIN_IMAGE_WIDTH = 176;

    private final Container container;
    private final int containerSlotCount;
    private final int columns;
    private final int rows;
    private final int imageWidth;
    private final int imageHeight;
    private final int playerInventoryX;
    private final int playerInventoryY;

    public CondensedChestMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(StorageChestTier.QIANKUN_I.slots()));
    }

    public CondensedChestMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, new SimpleContainer(readContainerSize(data)));
    }

    public CondensedChestMenu(int id, Inventory inventory, Container container) {
        super(ModMenuTypes.CONDENSED_CHEST.get(), id);
        this.container = container;
        this.containerSlotCount = sanitizeContainerSize(container.getContainerSize());
        this.columns = columnsFor(containerSlotCount);
        this.rows = (containerSlotCount + columns - 1) / columns;
        this.imageWidth = Math.max(MIN_IMAGE_WIDTH, columns * 18 + 16);
        this.imageHeight = rows * 18 + 114;
        this.playerInventoryX = (imageWidth - 9 * 18) / 2;
        this.playerInventoryY = rows * 18 + 31;
        container.startOpen(inventory.player);

        for (int slotIndex = 0; slotIndex < containerSlotCount; slotIndex++) {
            int row = slotIndex / columns;
            int col = slotIndex % columns;
            addSlot(new Slot(container, slotIndex, 8 + col * 18, 18 + row * 18, Slot.Section.CONTAINER));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9,
                        playerInventoryX + col * 18, playerInventoryY + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, playerInventoryX + col * 18, playerInventoryY + 58, Slot.Section.HOTBAR));
        }
        addSpaceRingSidebar(inventory, imageWidth + 8, 18);
    }

    private void addSpaceRingSidebar(Inventory inventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, left, top)) {
            addSlot(slot);
        }
    }

    public int containerSlotCount() { return containerSlotCount; }
    public int columns() { return columns; }
    public int rows() { return rows; }
    public int imageWidth() { return imageWidth; }
    public int imageHeight() { return imageHeight; }
    public int playerInventoryX() { return playerInventoryX; }
    public int playerInventoryY() { return playerInventoryY; }

    public boolean usesContainer(Container other) {
        return container == other || container instanceof CompoundContainer compound && compound.contains(other);
    }

    @Override
    public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        int playerInventoryStart = containerSlotCount;
        int playerInventoryEnd = playerInventoryStart + 27;
        int hotbarStart = playerInventoryEnd;
        int hotbarEnd = hotbarStart + 9;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < containerSlotCount) {
            if (!moveItemStackTo(stack, playerInventoryStart, hotbarEnd, true)
                    && !moveItemStackTo(stack, hotbarEnd, slots.size(), false)) return ItemStack.EMPTY;
        } else if (slot instanceof InventorySpaceRingSlot) {
            if (!moveIntoContainer(stack)) return ItemStack.EMPTY;
        } else if (!moveIntoContainer(stack)) {
            if (index < hotbarStart) {
                if (!moveItemStackTo(stack, hotbarStart, hotbarEnd, false)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, playerInventoryStart, playerInventoryEnd, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    private boolean moveIntoContainer(ItemStack stack) {
        boolean moved = moveItemStackTo(stack, 0, containerSlotCount, false);
        if (moved) {
            container.setChanged();
            broadcastChanges();
        }
        return moved;
    }

    private static int readContainerSize(RegistryFriendlyByteBuf data) {
        return sanitizeContainerSize(data == null ? StorageChestTier.QIANKUN_I.slots() : data.readVarInt());
    }

    private static int sanitizeContainerSize(int size) {
        return Math.max(1, Math.min(MAX_CONTAINER_SLOTS, size));
    }

    private static int columnsFor(int slots) {
        if (slots <= 54) return 9;
        if (slots == 72 || slots == 108) return 12;
        if (slots == 90) return 15;
        if (slots <= 216) return 18;
        return 27;
    }
}
