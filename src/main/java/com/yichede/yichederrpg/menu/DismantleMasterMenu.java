package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.equipment.EquipmentSetHelper;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class DismantleMasterMenu extends AbstractContainerMenu {

    public static final int SLOT_EQUIPMENT = 0;
    public static final int GRID_COLUMNS = 5;
    public static final int GRID_ROWS = 3;
    public static final int SLOT_COUNT = GRID_COLUMNS * GRID_ROWS;
    private static final int INPUT_LEFT = 22;
    private static final int INPUT_TOP = 31;

    private final SimpleContainer dismantleInventory;

    public DismantleMasterMenu(int id, Inventory inventory) {
        super(ModMenuTypes.DISMANTLE_MASTER.get(), id);
        this.dismantleInventory = new SimpleContainer(SLOT_COUNT);
        this.dismantleInventory.startOpen(inventory.player);

        for (int row = 0; row < GRID_ROWS; row++) {
            for (int column = 0; column < GRID_COLUMNS; column++) {
                int slotIndex = column + row * GRID_COLUMNS;
                addSlot(new Slot(this.dismantleInventory, slotIndex,
                        INPUT_LEFT + column * 18, INPUT_TOP + row * 18, Slot.Section.INPUT) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return isValidDismantleTarget(stack);
                    }
                });
            }
        }

        layoutPlayerInventory(inventory, 41, 112);
        addSpaceRingSidebar(inventory, 252, 112);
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

    private void addSpaceRingSidebar(Inventory inventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, left, top)) {
            addSlot(slot);
        }
    }

    public ItemStack getEquipmentStack() {
        return dismantleInventory.getItem(SLOT_EQUIPMENT);
    }

    public ItemStack getDismantleStack(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return ItemStack.EMPTY;
        }
        return dismantleInventory.getItem(slot);
    }

    public List<ItemStack> getDismantleStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = dismantleInventory.getItem(slot);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    public boolean hasAnyValidDismantleTarget() {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (isValidDismantleTarget(dismantleInventory.getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    public ItemStack removeDismantleStack(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            return ItemStack.EMPTY;
        }
        return dismantleInventory.removeItemNoUpdate(slot);
    }

    public static boolean isValidDismantleTarget(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (!RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false)) {
            return false;
        }
        String setId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_ID, "");
        return !EquipmentSetHelper.isStarterSet(stack) && !com.yichede.yichederrpg.equipment.EquipmentProgression.isFirstJobStarterSetId(setId);
    }

    public static List<Component> getPreviewLines(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        if (stack.isEmpty()) {
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.empty"));
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.starter_blocked"));
            return lines;
        }
        if (!isValidDismantleTarget(stack)) {
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.invalid"));
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.only_rpg"));
            return lines;
        }

        DismantleReward reward = DismantleReward.preview(stack);
        lines.add(Component.translatable("tooltip.yichederrpg.dismantle.failure_rate", (int) Math.round(reward.failureChance() * 100.0)));
        lines.add(Component.translatable("tooltip.yichederrpg.dismantle.expected"));
        for (ItemStack rewardStack : reward.guaranteedRewards()) {
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.reward", rewardStack.getHoverName(), rewardStack.getCount()));
        }
        for (DismantleReward.ChanceReward chanceReward : reward.chanceRewards()) {
            ItemStack rewardStack = chanceReward.stack();
            lines.add(Component.translatable(
                    "tooltip.yichederrpg.dismantle.chance_reward",
                    (int) Math.round(chanceReward.chance() * 100.0),
                    rewardStack.getHoverName(),
                    rewardStack.getCount()));
        }
        return lines;
    }

    public static List<Component> getBatchPreviewLines(List<ItemStack> stacks) {
        List<Component> lines = new ArrayList<>();
        List<ItemStack> validStacks = stacks.stream()
                .filter(DismantleMasterMenu::isValidDismantleTarget)
                .toList();
        if (validStacks.isEmpty()) {
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.empty"));
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.only_rpg"));
            return lines;
        }

        List<ItemStack> guaranteed = new ArrayList<>();
        double failureSum = 0.0D;
        boolean hasChanceRewards = false;
        for (ItemStack stack : validStacks) {
            DismantleReward reward = DismantleReward.preview(stack);
            failureSum += reward.failureChance();
            for (ItemStack rewardStack : reward.guaranteedRewards()) {
                mergeReward(guaranteed, rewardStack);
            }
            hasChanceRewards = hasChanceRewards || !reward.chanceRewards().isEmpty();
        }

        lines.add(Component.translatable("tooltip.yichederrpg.dismantle.batch_count", validStacks.size()));
        lines.add(Component.translatable(
                "tooltip.yichederrpg.dismantle.average_failure_rate",
                (int) Math.round(failureSum / validStacks.size() * 100.0D)));
        lines.add(Component.translatable("tooltip.yichederrpg.dismantle.expected"));

        int maxRewards = 4;
        for (int i = 0; i < guaranteed.size() && i < maxRewards; i++) {
            ItemStack rewardStack = guaranteed.get(i);
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.reward",
                    rewardStack.getHoverName(), rewardStack.getCount()));
        }
        if (guaranteed.size() > maxRewards) {
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.more_rewards",
                    guaranteed.size() - maxRewards));
        }
        if (hasChanceRewards) {
            lines.add(Component.translatable("tooltip.yichederrpg.dismantle.bonus"));
        }
        return lines;
    }

    private static void mergeReward(List<ItemStack> rewards, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (ItemStack existing : rewards) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(stack.getCount());
                return;
            }
        }
        rewards.add(stack.copy());
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = dismantleInventory.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
                }
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack stack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            stack = slotStack.copy();
            if (index >= SLOT_COUNT) {
                if (!moveItemStackTo(slotStack, 0, SLOT_COUNT, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!moveItemStackTo(slotStack, SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            }
            if (slotStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            slot.onTake(player, slotStack);
        }
        return stack;
    }
}
