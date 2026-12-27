package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.item.SpaceRingItem;
import com.yichede.yichederrpg.item.StorageRingSorter;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SpaceRingInventory implements Container {
    private final Player owner;

    public SpaceRingInventory(Player owner) {
        this.owner = owner;
    }

    @Override
    public int getContainerSize() {
        return SpaceRingItem.MAX_SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        ItemStack ring = activeRing();
        return ring.isEmpty() || !SpaceRingItem.hasStoredItems(ring);
    }

    @Override
    public ItemStack getItem(int slot) {
        ItemStack ring = activeRing();
        if (ring.isEmpty() || slot < 0 || slot >= getContainerSize()) {
            return ItemStack.EMPTY;
        }
        return SpaceRingItem.normalizeStoredItems(ring).get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack ring = activeRing();
        if (ring.isEmpty() || slot < 0 || slot >= getContainerSize()) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> stored = SpaceRingItem.normalizeStoredItems(ring);
        ItemStack removed = ContainerHelper.removeItem(stored, slot, amount);
        if (!removed.isEmpty()) {
            save(ring, stored);
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack ring = activeRing();
        if (ring.isEmpty() || slot < 0 || slot >= getContainerSize()) {
            return ItemStack.EMPTY;
        }
        List<ItemStack> stored = SpaceRingItem.normalizeStoredItems(ring);
        ItemStack removed = ContainerHelper.takeItem(stored, slot);
        if (!removed.isEmpty()) {
            save(ring, stored);
        }
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack ring = activeRing();
        if (ring.isEmpty() || slot < 0 || slot >= getContainerSize()) {
            return;
        }
        if (!stack.isEmpty() && !canPlaceItem(slot, stack)) {
            return;
        }
        List<ItemStack> stored = SpaceRingItem.normalizeStoredItems(ring);
        ItemStack storedStack = stack;
        if (!storedStack.isEmpty() && storedStack.getCount() > getMaxStackSize()) {
            storedStack = storedStack.copyWithCount(getMaxStackSize());
        }
        stored.set(slot, storedStack);
        save(ring, stored);
    }

    @Override
    public void setChanged() {
        if (owner instanceof ServerPlayer serverPlayer) {
            SyncAccessoriesPacket.sync(serverPlayer);
            serverPlayer.containerMenu.broadcastChanges();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return hasRing() && isSlotUnlocked(slot) && SpaceRingItem.isAllowedItem(stack);
    }

    @Override
    public void clearContent() {
        ItemStack ring = activeRing();
        if (ring.isEmpty()) {
            return;
        }
        List<ItemStack> stored = SpaceRingItem.normalizeStoredItems(ring);
        for (int i = 0; i < stored.size(); i++) {
            stored.set(i, ItemStack.EMPTY);
        }
        save(ring, stored);
    }

    public boolean hasRing() {
        return !activeRing().isEmpty();
    }

    public boolean isSlotUnlocked(int slot) {
        ItemStack ring = activeRing();
        return !ring.isEmpty() && slot >= 0 && slot < SpaceRingItem.getSlotCount(ring);
    }

    public static boolean sortActiveRing(ServerPlayer player) {
        AccessoryContainer container = RpgPlayerBridge.accessories(player);
        ItemStack ring = container.getItem(AccessoryContainer.SLOT_RING);
        if (!ring.is(ModItems.SPACE_RING.get())) {
            return false;
        }

        List<ItemStack> sorted = StorageRingSorter.compactAndSort(
                SpaceRingItem.normalizeStoredItems(ring),
                SpaceRingItem.MAX_SLOT_COUNT,
                SpaceRingItem::isAllowedItem,
                SpaceRingItem::sortCategory
        );
        RpgItemDataBridge.set(ring, ModDataComponents.SPACE_RING_ITEMS, sorted);
        SyncAccessoriesPacket.sync(player);
        player.containerMenu.broadcastChanges();
        return true;
    }

    public static boolean stackActiveRingIntoOpenMenu(ServerPlayer player) {
        AccessoryContainer container = RpgPlayerBridge.accessories(player);
        ItemStack ring = container.getItem(AccessoryContainer.SLOT_RING);
        if (!ring.is(ModItems.SPACE_RING.get())) {
            return false;
        }

        AbstractContainerMenu menu = player.containerMenu;
        List<ItemStack> stored = SpaceRingItem.normalizeStoredItems(ring);
        int unlockedSlots = SpaceRingItem.getSlotCount(ring);
        boolean movedAny = false;

        for (int i = 0; i < unlockedSlots; i++) {
            ItemStack source = stored.get(i);
            if (source.isEmpty()) {
                continue;
            }
            int before = source.getCount();
            stackIntoExistingMenuSlots(menu, source);
            if (source.isEmpty()) {
                stored.set(i, ItemStack.EMPTY);
            }
            movedAny |= source.getCount() < before;
        }

        if (!movedAny) {
            return false;
        }

        RpgItemDataBridge.set(ring, ModDataComponents.SPACE_RING_ITEMS, stored);
        player.getInventory().setChanged();
        SyncAccessoriesPacket.sync(player);
        player.containerMenu.broadcastChanges();
        return true;
    }

    private static void stackIntoExistingMenuSlots(AbstractContainerMenu menu, ItemStack source) {
        for (Slot slot : menu.slots) {
            if (source.isEmpty()) {
                return;
            }
            if (slot instanceof InventorySpaceRingSlot || !slot.hasItem()) {
                continue;
            }
            ItemStack existing = slot.getItem();
            if (!ItemStack.isSameItemSameComponents(existing, source) || !slot.mayPlace(source)) {
                continue;
            }
            int limit = Math.min(slot.getMaxStackSize(source), existing.getMaxStackSize());
            int room = limit - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int moved = Math.min(room, source.getCount());
            existing.grow(moved);
            source.shrink(moved);
            slot.setChanged();
        }
    }

    private ItemStack activeRing() {
        AccessoryContainer container = RpgPlayerBridge.accessories(owner);
        ItemStack ring = container.getItem(AccessoryContainer.SLOT_RING);
        return ring.is(ModItems.SPACE_RING.get()) ? ring : ItemStack.EMPTY;
    }

    private void save(ItemStack ring, List<ItemStack> stored) {
        RpgItemDataBridge.set(ring, ModDataComponents.SPACE_RING_ITEMS, stored);
        setChanged();
    }
}
