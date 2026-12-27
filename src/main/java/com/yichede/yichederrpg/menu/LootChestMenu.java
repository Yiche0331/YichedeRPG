package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class LootChestMenu extends ChestMenu {
    private static final int LOOT_SLOT_COUNT = 54;
    private static final int PLAYER_INVENTORY_SLOT_COUNT = 36;
    private static final int PLAYER_INVENTORY_START = LOOT_SLOT_COUNT;
    private static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + PLAYER_INVENTORY_SLOT_COUNT;

    private final Container container;
    private final DataSlot currentPageData;
    private final DataSlot totalPagesData;

    public LootChestMenu(int id, Inventory playerInv) {
        this(id, playerInv, new SimpleContainer(LOOT_SLOT_COUNT));
    }

    public LootChestMenu(int id, Inventory playerInv, Container container) {
        super(ModMenuTypes.LOOT_CHEST.get(), id, playerInv, container, 6);
        this.container = container;
        this.currentPageData = addDataSlot(new DataSlot() {
            private int value;

            @Override
            public int get() {
                return container instanceof PagedLootContainer paged ? paged.getCurrentPage() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        this.totalPagesData = addDataSlot(new DataSlot() {
            private int value = 1;

            @Override
            public int get() {
                return container instanceof PagedLootContainer paged ? paged.getTotalPages() : value;
            }

            @Override
            public void set(int value) {
                this.value = Math.max(1, value);
            }
        });
        addSpaceRingSidebar(playerInv);
    }

    @Override
    protected Slot addSlot(Slot slot) {
        if (this.slots.size() < LOOT_SLOT_COUNT) {
            return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y, slot.getSection()) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        return super.addSlot(slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < LOOT_SLOT_COUNT) {
            if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, true)
                    && !moveItemStackTo(stack, PLAYER_INVENTORY_END, this.slots.size(), false)) {
                return ItemStack.EMPTY;
            }
        } else if (slot instanceof InventorySpaceRingSlot) {
            if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (index < PLAYER_INVENTORY_END) {
            if (!moveItemStackTo(stack, PLAYER_INVENTORY_END, this.slots.size(), false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, original);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    public int getCurrentPage() {
        return currentPageData.get();
    }

    public int getTotalPages() {
        return Math.max(1, totalPagesData.get());
    }

    public void changePage(int delta) {
        if (container instanceof PagedLootContainer paged) {
            paged.changePage(delta);
            broadcastChanges();
        }
    }

    public void claimAll(ServerPlayer player) {
        if (container instanceof PagedLootContainer paged) {
            paged.claimAll(player);
            broadcastChanges();
        }
    }

    private void addSpaceRingSidebar(Inventory inventory) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, 184, 18)) {
            addSlot(slot);
        }
    }

    public interface PagedLootContainer {
        int getCurrentPage();

        int getTotalPages();

        void changePage(int delta);

        void claimAll(ServerPlayer player);
    }
}
