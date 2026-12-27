package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import com.yichede.yichederrpg.registry.ModItems;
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
public class GrownChaosFruitTreeCoreMenu extends AbstractContainerMenu {
    public static final int BUTTON_FEED = 0;
    public static final int BUTTON_BLOOM = 1;
    public static final int BUTTON_CULTIVATE_SAPLING = 2;
    public static final int TREE_SLOT_COUNT = DormantChaosFruitTreeCoreBlockEntity.GROWN_INPUT_COUNT;
    public static final int PLAYER_INVENTORY_START = TREE_SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;

    private static final int INPUT_X = 50;
    private static final int INPUT_Y = 38;
    private static final int PLAYER_INVENTORY_X = 75;
    private static final int PLAYER_INVENTORY_Y = 184;
    private static final int HOTBAR_Y = 242;

    private final Container container;
    private final ContainerData data;

    public GrownChaosFruitTreeCoreMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(DormantChaosFruitTreeCoreBlockEntity.SLOT_COUNT),
                new SimpleContainerData(DormantChaosFruitTreeCoreBlockEntity.DATA_COUNT));
    }

    public GrownChaosFruitTreeCoreMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.GROWN_CHAOS_FRUIT_TREE_CORE.get(), id);
        checkContainerSize(container, DormantChaosFruitTreeCoreBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, DormantChaosFruitTreeCoreBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addInputSlots(container);
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 320, PLAYER_INVENTORY_Y);
        addDataSlots(data);
    }

    private void addInputSlots(Container container) {
        int slot = DormantChaosFruitTreeCoreBlockEntity.GROWN_INPUT_START;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new NutrientSlot(container, slot++, INPUT_X + column * 18, INPUT_Y + row * 18));
            }
        }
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

    public int fruitNutrients() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_FRUIT_NUTRIENTS);
    }

    public int requiredFruitNutrients() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_REQUIRED_FRUIT_NUTRIENTS);
    }

    public int requiredSaplingNutrients() {
        return wild() ? DormantChaosFruitTreeCoreBlockEntity.WILD_REQUIRED_SAPLING_NUTRIENTS
                : DormantChaosFruitTreeCoreBlockEntity.REQUIRED_SAPLING_NUTRIENTS;
    }

    public int requiredSaplingDaoFruits() {
        return wild() ? DormantChaosFruitTreeCoreBlockEntity.WILD_REQUIRED_SAPLING_DAO_FRUITS
                : DormantChaosFruitTreeCoreBlockEntity.REQUIRED_SAPLING_DAO_FRUITS;
    }

    public int requiredSaplingChaosEssence() {
        return wild() ? DormantChaosFruitTreeCoreBlockEntity.WILD_REQUIRED_SAPLING_CHAOS_ESSENCE
                : DormantChaosFruitTreeCoreBlockEntity.REQUIRED_SAPLING_CHAOS_ESSENCE;
    }

    public int requiredSaplingHighPurityPowder() {
        return wild() ? DormantChaosFruitTreeCoreBlockEntity.WILD_REQUIRED_SAPLING_HIGH_PURITY_POWDER
                : DormantChaosFruitTreeCoreBlockEntity.REQUIRED_SAPLING_HIGH_PURITY_POWDER;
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

    public int upkeepNutrientGain() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_UPKEEP_NUTRIENT_GAIN);
    }

    public boolean usesAmbientAura() {
        return wild() && poolCapacity() <= 0;
    }

    public int lastFruitCount() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_LAST_FRUIT_COUNT);
    }

    public boolean vital() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_VITAL) > 0;
    }

    public boolean wild() {
        return data.get(DormantChaosFruitTreeCoreBlockEntity.DATA_WILD) > 0;
    }

    public int fruitWidth(int width) {
        int required = requiredFruitNutrients();
        return required <= 0 ? 0 : Math.min(width, (int) ((long) fruitNutrients() * width / required));
    }

    public int poolLiquidWidth(int width) {
        int capacity = poolCapacity();
        return capacity <= 0 ? 0 : Math.max(0, Math.min(width, poolLiquid() * width / capacity));
    }

    public boolean canFeed() {
        if (!vital()) {
            return false;
        }
        if (fruitNutrients() >= requiredSaplingNutrients()) {
            return false;
        }
        for (int i = 0; i < TREE_SLOT_COUNT; i++) {
            ItemStack stack = slots.get(i).getItem();
            if (!stack.isEmpty()
                    && DormantChaosFruitTreeCoreBlockEntity.grownNutrientValue(stack) > 0
                    && !DormantChaosFruitTreeCoreBlockEntity.isSaplingMaterial(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean canBloom() {
        return vital() && fruitNutrients() >= requiredFruitNutrients();
    }

    public boolean canCultivateSapling() {
        return vital()
                && fruitNutrients() >= requiredSaplingNutrients()
                && countItem(ModItems.CHAOS_DAO_FRUIT.get().asItem()) >= requiredSaplingDaoFruits()
                && countItem(ModItems.UNSTABLE_CHAOS_ESSENCE.get().asItem()) >= requiredSaplingChaosEssence()
                && countItem(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get().asItem()) >= requiredSaplingHighPurityPowder();
    }

    private int countItem(net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < TREE_SLOT_COUNT; i++) {
            ItemStack stack = slots.get(i).getItem();
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (player instanceof ServerPlayer serverPlayer
                && container instanceof DormantChaosFruitTreeCoreBlockEntity core) {
            if (id == BUTTON_FEED) {
                core.feedGrownTree(serverPlayer);
                return true;
            }
            if (id == BUTTON_BLOOM) {
                core.bloomGrownTree(serverPlayer);
                return true;
            }
            if (id == BUTTON_CULTIVATE_SAPLING) {
                core.cultivateSapling(serverPlayer);
                return true;
            }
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
                if (DormantChaosFruitTreeCoreBlockEntity.grownNutrientValue(stack) > 0) {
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

    private static class NutrientSlot extends Slot {
        NutrientSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return DormantChaosFruitTreeCoreBlockEntity.grownNutrientValue(stack) > 0;
        }
    }
}
