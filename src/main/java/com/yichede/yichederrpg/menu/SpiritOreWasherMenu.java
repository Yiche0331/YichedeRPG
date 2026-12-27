package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.blockentity.SpiritOreWasherBlockEntity;
import com.yichede.yichederrpg.machine.SpiritOreWashingRecipes;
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
import net.minecraft.world.item.Items;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritOreWasherMenu extends AbstractContainerMenu {
    public static final int BUTTON_WATER = 0;
    public static final int BUTTON_YIELD = 1;
    public static final int BUTTON_PURITY = 2;
    public static final int BUTTON_SIDE_START = 10;
    public static final int INPUT_X = 29;
    public static final int INPUT_Y = 45;
    public static final int OUTPUT_X = 202;
    public static final int OUTPUT_Y = 40;
    public static final int WATER_BUCKET_X = 121;
    public static final int EMPTY_BUCKET_X = 139;
    public static final int FLUID_BUCKET_Y = 48;
    public static final int PLAYER_X = 55;
    public static final int PLAYER_Y = 190;
    private static final int PLAYER_START = SpiritOreWasherBlockEntity.SLOT_COUNT;
    private static final int PLAYER_END = PLAYER_START + 36;
    private final Container container;
    private final ContainerData data;

    public SpiritOreWasherMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SpiritOreWasherBlockEntity.SLOT_COUNT),
                new SimpleContainerData(SpiritOreWasherBlockEntity.DATA_COUNT));
    }

    public SpiritOreWasherMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.SPIRIT_ORE_WASHER.get(), id);
        checkContainerSize(container, SpiritOreWasherBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, SpiritOreWasherBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        for (int row = 0; row < 2; row++) for (int col = 0; col < 2; col++)
            addSlot(new OreSlot(container, row * 2 + col, INPUT_X + col * 18, INPUT_Y + row * 18));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++)
            addSlot(new OutputSlot(container, SpiritOreWasherBlockEntity.OUTPUT_START + row * 3 + col,
                    OUTPUT_X + col * 18, OUTPUT_Y + row * 18));
        addSlot(new WaterSlot(container, SpiritOreWasherBlockEntity.SLOT_WATER_BUCKET,
                WATER_BUCKET_X, FLUID_BUCKET_Y));
        addSlot(new OutputSlot(container, SpiritOreWasherBlockEntity.SLOT_EMPTY_BUCKET,
                EMPTY_BUCKET_X, FLUID_BUCKET_Y));
        addPlayerInventory(inventory, PLAYER_X, PLAYER_Y);
        addDataSlots(data);
    }

    private void addPlayerInventory(Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18, Slot.Section.INVENTORY));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, x + col * 18, y + 58, Slot.Section.HOTBAR));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(container instanceof SpiritOreWasherBlockEntity washer)) return false;
        if (id >= BUTTON_WATER && id <= BUTTON_PURITY) return washer.setMode(id);
        return id >= BUTTON_SIDE_START && id < BUTTON_SIDE_START + 6
                && washer.cycleSideMode(id - BUTTON_SIDE_START);
    }

    public int progress() { return data.get(SpiritOreWasherBlockEntity.DATA_PROGRESS); }
    public int total() { return data.get(SpiritOreWasherBlockEntity.DATA_TOTAL); }
    public int status() { return data.get(SpiritOreWasherBlockEntity.DATA_STATUS); }
    public int mode() { return data.get(SpiritOreWasherBlockEntity.DATA_MODE); }
    public int water() { return data.get(SpiritOreWasherBlockEntity.DATA_WATER); }
    public int spirit() { return data.get(SpiritOreWasherBlockEntity.DATA_SPIRIT); }
    public int capacity() { return Math.max(0, data.get(SpiritOreWasherBlockEntity.DATA_CAPACITY)); }
    public int activeSlot() { return data.get(SpiritOreWasherBlockEntity.DATA_ACTIVE_SLOT); }
    public int sideMode(int sideId) { return data.get(SpiritOreWasherBlockEntity.DATA_SIDE_START + sideId); }
    public int progressWidth(int width) { return total() <= 0 ? 0 : Math.min(width, progress() * width / total()); }
    public int tankHeight(int height, boolean spiritTank) {
        int amount = spiritTank ? spirit() : water();
        return capacity() <= 0 ? 0 : (int)Math.max(0, Math.min(height, (long)amount * height / capacity()));
    }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index >= SpiritOreWasherBlockEntity.OUTPUT_START && index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) return ItemStack.EMPTY;
        } else if (index >= PLAYER_START) {
            if (stack.is(Items.WATER_BUCKET)) {
                if (!moveItemStackTo(stack, SpiritOreWasherBlockEntity.SLOT_WATER_BUCKET,
                        SpiritOreWasherBlockEntity.SLOT_WATER_BUCKET + 1, false)) return ItemStack.EMPTY;
            } else if (SpiritOreWashingRecipes.find(stack).isPresent()) {
                if (!moveItemStackTo(stack, SpiritOreWasherBlockEntity.INPUT_START,
                        SpiritOreWasherBlockEntity.INPUT_START + SpiritOreWasherBlockEntity.INPUT_COUNT, false)) return ItemStack.EMPTY;
            } else return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    private static class OreSlot extends Slot {
        OreSlot(Container container, int slot, int x, int y) { super(container, slot, x, y, Slot.Section.INPUT); }
        @Override public boolean mayPlace(ItemStack stack) { return SpiritOreWashingRecipes.find(stack).isPresent(); }
    }
    private static class WaterSlot extends Slot {
        WaterSlot(Container container, int slot, int x, int y) { super(container, slot, x, y, Slot.Section.SECOND_INPUT); }
        @Override public boolean mayPlace(ItemStack stack) { return stack.is(Items.WATER_BUCKET); }
    }
    private static class OutputSlot extends Slot {
        OutputSlot(Container container, int slot, int x, int y) { super(container, slot, x, y, Slot.Section.RESULT); }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }
}
