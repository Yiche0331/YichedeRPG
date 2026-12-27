package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import com.yichede.yichederrpg.network.packet.SyncAccessoryLightPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PlayerAccessoryInventory implements Container {

    private final Player owner;

    public PlayerAccessoryInventory(Player owner) {
        this.owner = owner;
    }

    @Override
    public int getContainerSize() {
        return AccessoryContainer.SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        AccessoryContainer container = container();
        for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
            if (!container.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return container().getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(container().getItems(), slot, amount);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(container().getItems(), slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= AccessoryContainer.SLOT_COUNT) {
            return;
        }

        ItemStack stored = stack;
        if (!stored.isEmpty() && stored.getCount() > 1) {
            stored = stored.copyWithCount(1);
        }
        container().setItem(slot, stored);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        if (owner instanceof ServerPlayer serverPlayer) {
            SyncAccessoriesPacket.sync(serverPlayer);
            SyncAccessoryLightPacket.syncTrackingAndSelf(serverPlayer);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return AccessoryContainer.isValidForSlot(slot, stack);
    }

    @Override
    public void clearContent() {
        AccessoryContainer container = container();
        for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
            container.setItem(i, ItemStack.EMPTY);
        }
        setChanged();
    }

    private AccessoryContainer container() {
        return RpgPlayerBridge.accessories(owner);
    }
}
