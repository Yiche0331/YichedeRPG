package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.blockentity.SpiritStoneLiquefierBlockEntity;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.registry.ModMenuTypes;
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
public class SpiritStoneLiquefierMenu extends AbstractContainerMenu {
    public static final int BUTTON_SIDE_START = 10;
    private static final int PLAYER_START = SpiritStoneLiquefierBlockEntity.SLOT_COUNT;
    private static final int PLAYER_END = PLAYER_START + 36;
    private final Container container;
    private final ContainerData data;

    public SpiritStoneLiquefierMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SpiritStoneLiquefierBlockEntity.SLOT_COUNT),
                new SimpleContainerData(SpiritStoneLiquefierBlockEntity.DATA_COUNT));
    }

    public SpiritStoneLiquefierMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.SPIRIT_STONE_LIQUEFIER.get(), id);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, SpiritStoneLiquefierBlockEntity.SLOT_INPUT, 52, 52, Slot.Section.INPUT) {
            @Override public boolean mayPlace(ItemStack stack) { return SpiritStoneItem.liquidValue(stack) > 0; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col + row * 9 + 9, 35 + col * 18, 137 + row * 18, Slot.Section.INVENTORY));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 35 + col * 18, 195, Slot.Section.HOTBAR));
        addDataSlots(data);
    }

    public int progress() { return data.get(SpiritStoneLiquefierBlockEntity.DATA_PROGRESS); }
    public int total() { return data.get(SpiritStoneLiquefierBlockEntity.DATA_TOTAL); }
    public int status() { return data.get(SpiritStoneLiquefierBlockEntity.DATA_STATUS); }
    public int amount() { return data.get(SpiritStoneLiquefierBlockEntity.DATA_AMOUNT); }
    public int capacity() { return Math.max(0, data.get(SpiritStoneLiquefierBlockEntity.DATA_CAPACITY)); }
    public int sideMode(int sideId) { return data.get(SpiritStoneLiquefierBlockEntity.DATA_SIDE_START + sideId); }
    public int progressWidth(int width) { return total() <= 0 ? 0 : Math.min(width, progress() * width / total()); }
    public int tankHeight(int height) { return capacity() <= 0 ? 0 : (int)Math.max(0, Math.min(height, (long)amount() * height / capacity())); }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }
    @Override public boolean clickMenuButton(Player player, int id) {
        return id >= BUTTON_SIDE_START && id < BUTTON_SIDE_START + 6
                && container instanceof SpiritStoneLiquefierBlockEntity liquefier
                && liquefier.cycleSideMode(id - BUTTON_SIDE_START);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index >= PLAYER_START) {
            if (SpiritStoneItem.liquidValue(stack) <= 0 || !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }
}
