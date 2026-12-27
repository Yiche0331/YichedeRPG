package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.SpiritGatheringPlatformBlockEntity;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import com.yichede.yichederrpg.spiritvein.SpiritVeinTier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritGatheringPlatformMenu extends AbstractContainerMenu {
    public static final int PLAYER_INVENTORY_START = SpiritGatheringPlatformBlockEntity.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;
    public static final int OUTPUT_SLOT_X = 104;
    public static final int OUTPUT_SLOT_Y = 35;
    public static final int PLAYER_INVENTORY_X = 34;
    public static final int PLAYER_INVENTORY_Y = 84;
    public static final int HOTBAR_Y = 142;

    private final Container container;
    private final ContainerData data;

    public SpiritGatheringPlatformMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SpiritGatheringPlatformBlockEntity.SLOT_COUNT),
                new SimpleContainerData(SpiritGatheringPlatformBlockEntity.DATA_COUNT));
    }

    public SpiritGatheringPlatformMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.SPIRIT_GATHERING_PLATFORM.get(), id);
        checkContainerSize(container, SpiritGatheringPlatformBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, SpiritGatheringPlatformBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int slot = SpiritGatheringPlatformBlockEntity.OUTPUT_START; slot < SpiritGatheringPlatformBlockEntity.OUTPUT_END; slot++) {
            addSlot(new OutputSlot(container, slot, OUTPUT_SLOT_X + slot * 18, OUTPUT_SLOT_Y));
        }
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 238, PLAYER_INVENTORY_Y);
        addDataSlots(data);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                        PLAYER_INVENTORY_X + column * 18,
                        PLAYER_INVENTORY_Y + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, PLAYER_INVENTORY_X + column * 18, HOTBAR_Y, Slot.Section.HOTBAR));
        }
    }

    private void addSpaceRingSidebar(Inventory inventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, left, top)) {
            addSlot(slot);
        }
    }

    public int status() {
        return data.get(SpiritGatheringPlatformBlockEntity.DATA_STATUS);
    }

    public int progressWidth(int width) {
        int total = data.get(SpiritGatheringPlatformBlockEntity.DATA_TOTAL);
        return total <= 0 ? 0 : Math.min(width, data.get(SpiritGatheringPlatformBlockEntity.DATA_PROGRESS) * width / total);
    }

    public int auraPercent() {
        int max = data.get(SpiritGatheringPlatformBlockEntity.DATA_VEIN_MAX_AURA);
        return max <= 0 ? 0 : Math.max(0, Math.min(100, data.get(SpiritGatheringPlatformBlockEntity.DATA_VEIN_AURA) * 100 / max));
    }

    public int veinAura() {
        return data.get(SpiritGatheringPlatformBlockEntity.DATA_VEIN_AURA);
    }

    public int veinMaxAura() {
        return data.get(SpiritGatheringPlatformBlockEntity.DATA_VEIN_MAX_AURA);
    }

    public SpiritVeinTier veinTier() {
        return tierByOrdinal(data.get(SpiritGatheringPlatformBlockEntity.DATA_VEIN_TIER));
    }

    public SpiritVeinTier outputTier() {
        return tierByOrdinal(data.get(SpiritGatheringPlatformBlockEntity.DATA_OUTPUT_TIER));
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index >= SpiritGatheringPlatformBlockEntity.OUTPUT_START
                    && index < SpiritGatheringPlatformBlockEntity.OUTPUT_END) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, result);
            } else if (index >= PLAYER_INVENTORY_START) {
                if (index < HOTBAR_START) {
                    if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return result;
    }

    private SpiritVeinTier tierByOrdinal(int ordinal) {
        SpiritVeinTier[] values = SpiritVeinTier.values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }

    private static class OutputSlot extends Slot {
        OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.RESULT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
