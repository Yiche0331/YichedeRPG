package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import com.yichede.yichederrpg.item.ChaosGourdItem;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosGourdContainer extends SimpleContainer {
    public static final int SLOT_COUNT = 27;

    private final ItemStack gourd;

    public ChaosGourdContainer(ItemStack gourd) {
        super(SLOT_COUNT);
        this.gourd = gourd;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < getContainerSize() && isConvertible(stack);
    }

    public int storedNutrients() {
        return ChaosGourdItem.storedNutrients(gourd);
    }

    public int capacity() {
        return ChaosGourdItem.capacity(gourd);
    }

    public boolean isFull() {
        int capacity = capacity();
        return capacity > 0 && storedNutrients() >= capacity;
    }

    public int convertAll() {
        int gained = 0;
        for (int i = 0; i < getContainerSize() && !isFull(); i++) {
            ItemStack stack = getItem(i);
            int value = nutrientValue(stack);
            if (value <= 0) {
                continue;
            }

            int space = capacity() - storedNutrients();
            int consumeCount = Math.min(stack.getCount(), requiredItemCount(space, value));
            int accepted = ChaosGourdItem.addNutrients(gourd, consumeCount * value);
            if (accepted <= 0) {
                continue;
            }

            int actuallyConsumed = requiredItemCount(accepted, value);
            actuallyConsumed = Math.min(actuallyConsumed, stack.getCount());
            stack.shrink(actuallyConsumed);
            gained += accepted;
            if (stack.isEmpty()) {
                setItem(i, ItemStack.EMPTY);
            } else {
                setChanged();
            }
        }
        return gained;
    }

    public boolean hasConvertibleInput() {
        if (isFull()) {
            return false;
        }
        for (int i = 0; i < getContainerSize(); i++) {
            if (nutrientValue(getItem(i)) > 0) {
                return true;
            }
        }
        return false;
    }

    public void returnContents(Player player) {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack stack = removeItemNoUpdate(i);
            if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }
    }

    public static boolean isConvertible(ItemStack stack) {
        return nutrientValue(stack) > 0;
    }

    private static int nutrientValue(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof ChaosGourdItem) {
            return 0;
        }
        return DormantChaosFruitTreeCoreBlockEntity.grownNutrientValue(stack);
    }

    private static int requiredItemCount(int remaining, int valuePerItem) {
        if (remaining <= 0 || valuePerItem <= 0) {
            return 0;
        }
        return (remaining + valuePerItem - 1) / valuePerItem;
    }
}
