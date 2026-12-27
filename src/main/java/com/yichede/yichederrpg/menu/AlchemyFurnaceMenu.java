package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.AlchemyFurnaceBlockEntity;
import com.yichede.yichederrpg.item.AlchemyFormulaItem;
import com.yichede.yichederrpg.item.HerbStorageItem;
import com.yichede.yichederrpg.item.PillFormulaStorageItem;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class AlchemyFurnaceMenu extends AbstractContainerMenu {
    public static final int PLAYER_SLOT_COUNT = 36;
    public static final int STORAGE_RING_SLOT_COUNT = 54;
    public static final int PLAYER_INVENTORY_START = AlchemyFurnaceBlockEntity.SLOT_COUNT;
    public static final int HERB_STORAGE_START = PLAYER_INVENTORY_START + PLAYER_SLOT_COUNT;
    public static final int HERB_STORAGE_END = HERB_STORAGE_START + STORAGE_RING_SLOT_COUNT;
    public static final int PILL_STORAGE_START = HERB_STORAGE_END;
    public static final int PILL_STORAGE_END = PILL_STORAGE_START + STORAGE_RING_SLOT_COUNT;

    private final Container container;
    private final Container herbStorage;
    private final Container pillStorage;
    private final ContainerData data;
    private final AlchemyFurnaceBlockEntity blockEntity;
    private final DataSlot herbStorageTierData;
    private final DataSlot pillStorageTierData;
    private final DataSlot herbStorageIndexData;
    private final DataSlot herbStorageCountData;
    private final DataSlot pillStorageIndexData;
    private final DataSlot pillStorageCountData;

    public AlchemyFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(AlchemyFurnaceBlockEntity.SLOT_COUNT),
                new SimpleContainerData(AlchemyFurnaceBlockEntity.DATA_COUNT), null);
    }

    public AlchemyFurnaceMenu(int id, Inventory inventory, AlchemyFurnaceBlockEntity blockEntity, ContainerData data) {
        this(id, inventory, blockEntity, data, blockEntity);
    }

    private AlchemyFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data,
                               AlchemyFurnaceBlockEntity blockEntity) {
        super(ModMenuTypes.ALCHEMY_FURNACE.get(), id);
        checkContainerSize(container, AlchemyFurnaceBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, AlchemyFurnaceBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.blockEntity = blockEntity;
        this.herbStorage = new SwitchableStorageRingContainer(inventory, true);
        this.pillStorage = new SwitchableStorageRingContainer(inventory, false);
        container.startOpen(inventory.player);
        herbStorage.startOpen(inventory.player);
        pillStorage.startOpen(inventory.player);

        addSlot(new AlchemySlot(container, AlchemyFurnaceBlockEntity.SLOT_FORMULA, 18, 27) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !isProcessing() && stack.getItem() instanceof AlchemyFormulaItem;
            }

            @Override
            public boolean mayPickup(Player player) {
                return !isProcessing();
            }
        });

        for (int i = 0; i < AlchemyFurnaceBlockEntity.MAX_INGREDIENT_SLOTS; i++) {
            int column = i % 4;
            int row = i / 4;
            addSlot(new AlchemySlot(container, AlchemyFurnaceBlockEntity.INGREDIENT_START + i,
                    18 + column * 18, 58 + row * 18));
        }

        for (int i = 0; i < AlchemyFurnaceBlockEntity.MAX_OPTIONAL_SLOTS; i++) {
            int column = i % 2;
            int row = i / 2;
            addSlot(new AlchemySlot(container, AlchemyFurnaceBlockEntity.OPTIONAL_START + i,
                    104 + column * 18, 58 + row * 18));
        }

        addSlot(new OutputSlot(container, AlchemyFurnaceBlockEntity.SLOT_MAIN_OUTPUT, 212, 58));
        addSlot(new OutputSlot(container, AlchemyFurnaceBlockEntity.SLOT_BYPRODUCT, 236, 58));
        addSlot(new AlchemySlot(container, AlchemyFurnaceBlockEntity.SLOT_FUEL, 170, 92));

        addDataSlots(data);
        this.herbStorageTierData = addDataSlot(new DataSlot() {
            private int value = herbStorage instanceof SwitchableStorageRingContainer herb ? herb.getTier() : -1;

            @Override
            public int get() {
                return herbStorage instanceof SwitchableStorageRingContainer herb ? herb.getTier() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        this.pillStorageTierData = addDataSlot(new DataSlot() {
            private int value = pillStorage instanceof SwitchableStorageRingContainer pill ? pill.getTier() : -1;

            @Override
            public int get() {
                return pillStorage instanceof SwitchableStorageRingContainer pill ? pill.getTier() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        this.herbStorageIndexData = addDataSlot(new DataSlot() {
            private int value = herbStorage instanceof SwitchableStorageRingContainer herb ? herb.selectedIndex() : -1;

            @Override
            public int get() {
                return herbStorage instanceof SwitchableStorageRingContainer herb ? herb.selectedIndex() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        this.herbStorageCountData = addDataSlot(new DataSlot() {
            private int value = herbStorage instanceof SwitchableStorageRingContainer herb ? herb.ringCount() : 0;

            @Override
            public int get() {
                return herbStorage instanceof SwitchableStorageRingContainer herb ? herb.ringCount() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        this.pillStorageIndexData = addDataSlot(new DataSlot() {
            private int value = pillStorage instanceof SwitchableStorageRingContainer pill ? pill.selectedIndex() : -1;

            @Override
            public int get() {
                return pillStorage instanceof SwitchableStorageRingContainer pill ? pill.selectedIndex() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        this.pillStorageCountData = addDataSlot(new DataSlot() {
            private int value = pillStorage instanceof SwitchableStorageRingContainer pill ? pill.ringCount() : 0;

            @Override
            public int get() {
                return pillStorage instanceof SwitchableStorageRingContainer pill ? pill.ringCount() : value;
            }

            @Override
            public void set(int value) {
                this.value = value;
            }
        });
        layoutPlayerInventory(inventory, 48, 146);
        layoutStorageRings();
        addSpaceRingSidebar(inventory, 368, 146);
    }

    public int progress() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_PROGRESS);
    }

    public int totalTicks() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_TOTAL);
    }

    public int status() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_STATUS);
    }

    public int mpBoostUsed() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_MP_BOOST);
    }

    public int tribulationIntegrity() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_TRIBULATION_INTEGRITY);
    }

    public int furnaceDamage() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_FURNACE_DAMAGE);
    }

    public int fuelTicks() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_FUEL);
    }

    public int maxFuelTicks() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_MAX_FUEL);
    }

    public int activeIngredientSlots() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_INGREDIENT_SLOTS);
    }

    public int activeOptionalSlots() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_OPTIONAL_SLOTS);
    }

    public int tierOrdinal() {
        return data.get(AlchemyFurnaceBlockEntity.DATA_TIER);
    }

    public boolean isCrafting() {
        return totalTicks() > 0 && progress() > 0;
    }

    public boolean isProcessing() {
        return totalTicks() > 0 && (status() == AlchemyFurnaceBlockEntity.STATUS_CRAFTING
                || status() == AlchemyFurnaceBlockEntity.STATUS_TRIBULATION);
    }

    public AlchemyFurnaceBlockEntity blockEntity() {
        return blockEntity;
    }

    public ItemStack getAlchemyStack(int containerSlot) {
        return container.getItem(containerSlot);
    }

    public boolean isAlchemySlotActive(int containerSlot) {
        if (containerSlot == AlchemyFurnaceBlockEntity.SLOT_FORMULA
                || containerSlot == AlchemyFurnaceBlockEntity.SLOT_MAIN_OUTPUT
                || containerSlot == AlchemyFurnaceBlockEntity.SLOT_BYPRODUCT
                || containerSlot == AlchemyFurnaceBlockEntity.SLOT_FUEL) {
            return true;
        }
        if (containerSlot >= AlchemyFurnaceBlockEntity.INGREDIENT_START
                && containerSlot < AlchemyFurnaceBlockEntity.OPTIONAL_START) {
            return containerSlot - AlchemyFurnaceBlockEntity.INGREDIENT_START < activeIngredientSlots();
        }
        if (containerSlot >= AlchemyFurnaceBlockEntity.OPTIONAL_START
                && containerSlot < AlchemyFurnaceBlockEntity.SLOT_MAIN_OUTPUT) {
            return containerSlot - AlchemyFurnaceBlockEntity.OPTIONAL_START < activeOptionalSlots();
        }
        return false;
    }

    public boolean hasHerbStorageRing() {
        return herbStorageTierData.get() >= 0;
    }

    public boolean hasPillStorageRing() {
        return pillStorageTierData.get() >= 0;
    }

    public int herbStorageUnlockedSlots() {
        int tier = herbStorageTierData.get();
        return tier < 0 ? 0 : HerbStorageItem.getSlotCountForTier(tier);
    }

    public int pillStorageUnlockedSlots() {
        int tier = pillStorageTierData.get();
        return tier < 0 ? 0 : PillFormulaStorageItem.getSlotCountForTier(tier);
    }

    public int herbStorageSelectedIndex() {
        return herbStorageIndexData.get();
    }

    public int herbStorageCount() {
        return herbStorageCountData.get();
    }

    public int pillStorageSelectedIndex() {
        return pillStorageIndexData.get();
    }

    public int pillStorageCount() {
        return pillStorageCountData.get();
    }

    public void switchStorageRing(boolean herbRing, int direction) {
        if (direction == 0) {
            return;
        }
        Container target = herbRing ? herbStorage : pillStorage;
        if (target instanceof SwitchableStorageRingContainer switchable) {
            switchable.switchRing(direction);
            broadcastFullState();
        }
    }

    public boolean isStorageMenuSlot(int menuSlot) {
        return menuSlot >= HERB_STORAGE_START && menuSlot < PILL_STORAGE_END;
    }

    public boolean isStorageMenuSlotLocked(int menuSlot) {
        if (menuSlot >= HERB_STORAGE_START && menuSlot < HERB_STORAGE_END) {
            return menuSlot - HERB_STORAGE_START >= herbStorageUnlockedSlots();
        }
        if (menuSlot >= PILL_STORAGE_START && menuSlot < PILL_STORAGE_END) {
            return menuSlot - PILL_STORAGE_START >= pillStorageUnlockedSlots();
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
        herbStorage.stopOpen(player);
        pillStorage.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index >= AlchemyFurnaceBlockEntity.SLOT_COUNT) {
                if (stack.getItem() instanceof AlchemyFormulaItem) {
                    if (!moveItemStackTo(stack, AlchemyFurnaceBlockEntity.SLOT_FORMULA, AlchemyFurnaceBlockEntity.SLOT_FORMULA + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (SpiritStoneItem.fuelTicks(stack) > 0) {
                    if (!moveItemStackTo(stack, AlchemyFurnaceBlockEntity.SLOT_FUEL, AlchemyFurnaceBlockEntity.SLOT_FUEL + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (AlchemyFurnaceBlockEntity.isOptionalMaterial(stack)) {
                    if (!moveItemStackTo(stack, AlchemyFurnaceBlockEntity.OPTIONAL_START,
                            AlchemyFurnaceBlockEntity.SLOT_MAIN_OUTPUT, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (HerbStorageItem.isAllowedItem(stack)) {
                    if (!moveItemStackTo(stack, AlchemyFurnaceBlockEntity.INGREDIENT_START,
                        AlchemyFurnaceBlockEntity.SLOT_MAIN_OUTPUT, false)) {
                        if (index >= HERB_STORAGE_START && index < PILL_STORAGE_END
                                && !moveItemStackTo(stack, PLAYER_INVENTORY_START, HERB_STORAGE_START, true)) {
                            return ItemStack.EMPTY;
                        }
                    }
                } else if (index >= HERB_STORAGE_START && index < PILL_STORAGE_END) {
                    if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HERB_STORAGE_START, true)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            } else if (!moveToStorageThenPlayer(stack)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            slot.onTake(player, stack);
        }
        return result;
    }

    private void layoutPlayerInventory(Inventory inventory, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, left + column * 18, top + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, left + column * 18, top + 58, Slot.Section.HOTBAR));
        }
    }

    private void layoutStorageRings() {
        for (int row = 0; row < 6; row++) {
            for (int column = 0; column < 9; column++) {
                int slot = column + row * 9;
                addSlot(new StorageRingSlot(herbStorage, slot, 14 + column * 18, 246 + row * 18, true));
            }
        }
        for (int row = 0; row < 6; row++) {
            for (int column = 0; column < 9; column++) {
                int slot = column + row * 9;
                addSlot(new StorageRingSlot(pillStorage, slot, 188 + column * 18, 246 + row * 18, false));
            }
        }
    }

    private void addSpaceRingSidebar(Inventory inventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, left, top)) {
            addSlot(slot);
        }
    }

    private boolean moveToStorageThenPlayer(ItemStack stack) {
        boolean moved = false;
        if (PillFormulaStorageItem.isAllowedItem(stack)) {
            moved = moveItemStackTo(stack, PILL_STORAGE_START, PILL_STORAGE_END, false);
        }
        if (!stack.isEmpty() && HerbStorageItem.isAllowedItem(stack)) {
            moved = moveItemStackTo(stack, HERB_STORAGE_START, HERB_STORAGE_END, false) || moved;
        }
        if (!stack.isEmpty()) {
            moved = moveItemStackTo(stack, PLAYER_INVENTORY_START, HERB_STORAGE_START, true) || moved;
        }
        return moved;
    }

    private class AlchemySlot extends Slot {
        AlchemySlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, slot == AlchemyFurnaceBlockEntity.SLOT_FUEL ? Slot.Section.FUEL : Slot.Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isAlchemySlotActive(getContainerSlot()) && container.canPlaceItem(getContainerSlot(), stack);
        }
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

    private class StorageRingSlot extends Slot {
        private final boolean herbRing;

        StorageRingSlot(Container container, int slot, int x, int y, boolean herbRing) {
            super(container, slot, x, y, Slot.Section.CONTAINER);
            this.herbRing = herbRing;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (herbRing && !hasHerbStorageRing()) {
                return false;
            }
            if (!herbRing && !hasPillStorageRing()) {
                return false;
            }
            if (herbRing) {
                return getContainerSlot() < herbStorageUnlockedSlots() && HerbStorageItem.isAllowedItem(stack);
            }
            return getContainerSlot() < pillStorageUnlockedSlots() && PillFormulaStorageItem.isAllowedItem(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return herbRing ? hasHerbStorageRing() : hasPillStorageRing();
        }
    }
}
