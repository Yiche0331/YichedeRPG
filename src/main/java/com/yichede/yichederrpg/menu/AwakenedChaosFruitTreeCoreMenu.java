package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.server.level.ServerPlayer;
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
public class AwakenedChaosFruitTreeCoreMenu extends AbstractContainerMenu {
    public static final int BUTTON_CULTIVATE = 0;
    public static final int TREE_SLOT_COUNT = 1;
    public static final int PLAYER_INVENTORY_START = TREE_SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;

    private static final int PLAYER_INVENTORY_X = 17;
    private static final int PLAYER_INVENTORY_Y = 132;
    private static final int HOTBAR_Y = 190;

    private final Container container;
    private final ContainerData data;

    public AwakenedChaosFruitTreeCoreMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(DormantChaosFruitTreeCoreBlockEntity.SLOT_COUNT),
                new SimpleContainerData(DormantChaosFruitTreeCoreBlockEntity.DATA_COUNT));
    }

    public AwakenedChaosFruitTreeCoreMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.AWAKENED_CHAOS_FRUIT_TREE_CORE.get(), id);
        checkContainerSize(container, DormantChaosFruitTreeCoreBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, DormantChaosFruitTreeCoreBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new CultivationSlot(container, DormantChaosFruitTreeCoreBlockEntity.SLOT_NUTRIENT, 42, 48));
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 204, PLAYER_INVENTORY_Y);
        addDataSlots(data);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9,
                        PLAYER_INVENTORY_X + column * 18, PLAYER_INVENTORY_Y + row * 18, Slot.Section.INVENTORY));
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

    public int cultivationNutrients() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_CULTIVATION_NUTRIENTS);
    }

    public int requiredCultivationNutrients() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_REQUIRED_CULTIVATION_NUTRIENTS);
    }

    public int poolLevel() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_POOL_LEVEL);
    }

    public int poolLiquid() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_POOL_LIQUID);
    }

    public int poolCapacity() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_POOL_CAPACITY);
    }

    public int upkeepIntervalSeconds() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_UPKEEP_INTERVAL_SECONDS);
    }

    public int upkeepLiquidCost() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_UPKEEP_LIQUID_COST);
    }

    public boolean vital() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_VITAL) > 0;
    }

    public boolean cultivationComplete() {
        return cultivationNutrients() >= requiredCultivationNutrients();
    }

    public int cultivationWidth(int width) {
        int required = requiredCultivationNutrients();
        return required <= 0 ? 0 : Math.min(width, cultivationNutrients() * width / required);
    }

    public int poolLiquidWidth(int width) {
        int capacity = poolCapacity();
        return capacity <= 0 ? 0 : Math.max(0, Math.min(width, poolLiquid() * width / capacity));
    }

    public boolean canCultivate() {
        if (cultivationComplete()) {
            return true;
        }
        Slot slot = slots.get(0);
        return vital()
                && slot.hasItem()
                && DormantChaosFruitTreeCoreBlockEntity.isCultivationItem(slot.getItem());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_CULTIVATE
                && player instanceof ServerPlayer serverPlayer
                && container instanceof DormantChaosFruitTreeCoreBlockEntity core) {
            core.cultivateAwakened(serverPlayer);
            return true;
        }
        return false;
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
            if (index >= PLAYER_INVENTORY_START) {
                if (DormantChaosFruitTreeCoreBlockEntity.isCultivationItem(stack)) {
                    if (!moveItemStackTo(stack, 0, TREE_SLOT_COUNT, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index < HOTBAR_START) {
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

    private static class CultivationSlot extends Slot {
        CultivationSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return DormantChaosFruitTreeCoreBlockEntity.isCultivationItem(stack);
        }
    }
}
