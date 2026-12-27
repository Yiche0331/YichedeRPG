package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.network.packet.SyncAccessoryLightPacket;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class AccessoryMenu extends AbstractContainerMenu {

    private final SimpleContainer accessoryContainer;
    @SuppressWarnings("unused")
    private final Player player;

    // Comment removed: encoding was corrupted.
    public AccessoryMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(AccessoryContainer.SLOT_COUNT));
    }

    // Comment removed: encoding was corrupted.
    public AccessoryMenu(int containerId, Inventory playerInventory, SimpleContainer accessoryInv) {
        super(ModMenuTypes.ACCESSORY.get(), containerId);
        this.player = playerInventory.player;
        this.accessoryContainer = accessoryInv;

        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        final int accessoryY = 20;
        final int accessoryGap = 22;
        final int accessoryTotalWidth = 16 + (AccessoryContainer.SLOT_COUNT - 1) * accessoryGap;
        final int accessoryStartX = (176 - accessoryTotalWidth) / 2;

        addSlot(new AccessorySlot(accessoryContainer, AccessoryContainer.SLOT_LANTERN,
                accessoryStartX, accessoryY, AccessoryContainer.SLOT_LANTERN, playerInventory.player));
        addSlot(new AccessorySlot(accessoryContainer, AccessoryContainer.SLOT_NECKLACE,
            accessoryStartX + accessoryGap, accessoryY, AccessoryContainer.SLOT_NECKLACE, playerInventory.player));
        addSlot(new AccessorySlot(accessoryContainer, AccessoryContainer.SLOT_RING,
            accessoryStartX + accessoryGap * 2, accessoryY, AccessoryContainer.SLOT_RING, playerInventory.player));

        // Comment removed: encoding was corrupted.
        layoutPlayerInventory(playerInventory, 8, 51);
    }

    private void layoutPlayerInventory(Inventory inventory, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, left + col * 18, top + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, left + col * 18, top + 58, Slot.Section.HOTBAR));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            result = slotStack.copy();

            if (index < AccessoryContainer.SLOT_COUNT) {
                // Comment removed: encoding was corrupted.
                if (!this.moveItemStackTo(slotStack, AccessoryContainer.SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Comment removed: encoding was corrupted.
                boolean moved = false;
                for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
                    if (AccessoryContainer.isValidForSlot(i, slotStack) && !this.slots.get(i).hasItem()) {
                        if (this.moveItemStackTo(slotStack, i, i + 1, false)) {
                            moved = true;
                            break;
                        }
                    }
                }
                if (!moved) return ItemStack.EMPTY;
            }

            if (slotStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // Comment removed: encoding was corrupted.
        if (player instanceof ServerPlayer serverPlayer) {
            AccessoryContainer container = RpgPlayerBridge.accessories(serverPlayer);
            for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
                container.setItem(i, accessoryContainer.getItem(i));
            }
            // Comment removed: encoding was corrupted.
            com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket.sync(serverPlayer);
            SyncAccessoryLightPacket.syncTrackingAndSelf(serverPlayer);
        }
    }

    public static AccessoryMenu createServerMenu(int containerId, Inventory playerInventory, ServerPlayer serverPlayer) {
        AccessoryContainer container = RpgPlayerBridge.accessories(serverPlayer);
        SimpleContainer inv = new SimpleContainer(AccessoryContainer.SLOT_COUNT);
        for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
            inv.setItem(i, container.getItem(i).copy());
        }
        return new AccessoryMenu(containerId, playerInventory, inv);
    }

    private static class AccessorySlot extends Slot {
        private final int slotType;
        private final Player player;

        public AccessorySlot(Container container, int index, int x, int y, int slotType, Player player) {
            super(container, index, x, y, Slot.Section.EQUIPMENT);
            this.slotType = slotType;
            this.player = player;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (!AccessoryContainer.isValidForSlot(slotType, stack)) {
                return false;
            }
            return true;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
