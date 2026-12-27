package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.blockentity.SpiritForgingAnvilBlockEntity;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritForgingAnvilMenu extends AbstractContainerMenu {
    public static final int SLOT_RESULT = SpiritForgingAnvilBlockEntity.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_START = SLOT_RESULT + 1;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_READY = 1;
    public static final int STATUS_INVALID = 2;
    public static final int STATUS_MISSING_ENERGY = 3;
    public static final int STATUS_MISSING_MATERIAL = 4;

    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 150;
    private static final int HOTBAR_Y = 208;
    private static final int BASE_ENERGY_COST = 100;
    private static final int ENERGY_COST_PER_UNIT = 120;

    private final Container container;
    private final ResultContainer resultSlots = new ResultContainer();
    private final ContainerData blockData;
    @Nullable
    private final SpiritForgingAnvilBlockEntity blockEntity;
    private final Player player;
    private final DataSlot status = DataSlot.standalone();
    private final DataSlot energyCost = DataSlot.standalone();
    private final DataSlot vanillaCost = DataSlot.standalone();
    private final DataSlot repairMaterialCost = DataSlot.standalone();
    private final DataSlot stabilizingCost = DataSlot.standalone();
    private final DataSlot highPurityCost = DataSlot.standalone();

    @Nullable
    private String itemName;

    public SpiritForgingAnvilMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SpiritForgingAnvilBlockEntity.SLOT_COUNT),
                new SimpleContainerData(SpiritForgingAnvilBlockEntity.DATA_COUNT));
    }

    public SpiritForgingAnvilMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.SPIRIT_FORGING_ANVIL.get(), id);
        checkContainerSize(container, SpiritForgingAnvilBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, SpiritForgingAnvilBlockEntity.DATA_COUNT);
        this.container = container;
        this.blockData = data;
        this.blockEntity = container instanceof SpiritForgingAnvilBlockEntity anvil ? anvil : null;
        this.player = inventory.player;

        addSlot(new LeftInputSlot(container, SpiritForgingAnvilBlockEntity.SLOT_LEFT, 45, 43));
        addSlot(new RightInputSlot(container, SpiritForgingAnvilBlockEntity.SLOT_RIGHT, 94, 43));
        addSlot(new FuelSlot(container, SpiritForgingAnvilBlockEntity.SLOT_FUEL, 45, 84));
        addSlot(new StabilizingSlot(container, SpiritForgingAnvilBlockEntity.SLOT_STABILIZING, 122, 84));
        addSlot(new HighPuritySlot(container, SpiritForgingAnvilBlockEntity.SLOT_HIGH_PURITY, 150, 84));
        addSlot(new OutputSlot(resultSlots, 0, 196, 43));
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 240, PLAYER_INVENTORY_Y);
        addDataSlots(blockData);
        addDataSlot(status);
        addDataSlot(energyCost);
        addDataSlot(vanillaCost);
        addDataSlot(repairMaterialCost);
        addDataSlot(stabilizingCost);
        addDataSlot(highPurityCost);
        createResult();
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

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == this.container) {
            createResult();
        }
    }

    private void createResult() {
        Operation operation = assembleOperation();
        resultSlots.setItem(0, operation.output());
        vanillaCost.set(operation.costUnits());
        energyCost.set(operation.energyCost());
        repairMaterialCost.set(operation.repairMaterialCost());
        stabilizingCost.set(operation.stabilizingCost());
        highPurityCost.set(operation.highPurityCost());
        status.set(operation.status());
        broadcastChanges();
    }

    private Operation assembleOperation() {
        ItemStack left = container.getItem(SpiritForgingAnvilBlockEntity.SLOT_LEFT);
        ItemStack right = container.getItem(SpiritForgingAnvilBlockEntity.SLOT_RIGHT);
        if (left.isEmpty()) {
            return Operation.empty(STATUS_IDLE);
        }
        if (!EnchantmentHelper.canStoreEnchantments(left) && !left.isDamageableItem()) {
            return Operation.empty(STATUS_INVALID);
        }

        ItemStack output = left.copy();
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(
                EnchantmentHelper.getEnchantmentsForCrafting(output));
        long priorRepairCost = left.getOrDefault(DataComponents.REPAIR_COST, 0)
                + right.getOrDefault(DataComponents.REPAIR_COST, 0);
        int costUnits = 0;
        int repairMaterialCount = 0;
        boolean changed = false;
        boolean enchantmentChanged = false;

        if (right.isEmpty() && output.isDamageableItem() && output.getDamageValue() > 0) {
            costUnits += fuelOnlyRepairCost(output);
            output.setDamageValue(0);
            changed = true;
        }

        if (!right.isEmpty()) {
            if (ItemDurabilityHandler.isRepairStoneRepairInput(left, right)) {
                int needed = ItemDurabilityHandler.calculateRepairStoneCost(EquipmentLevelHelper.getTotalGrowthLevel(left));
                if (right.getCount() < needed) {
                    return Operation.empty(STATUS_MISSING_MATERIAL);
                }
                output.setDamageValue(0);
                repairMaterialCount = needed;
                costUnits += Math.max(1, needed);
                changed = true;
            } else if (output.isDamageableItem() && left.isValidRepairItem(right)) {
                int repairAmount = Math.min(output.getDamageValue(), output.getMaxDamage() / 4);
                if (repairAmount <= 0) {
                    return Operation.empty(STATUS_INVALID);
                }
                int used = 0;
                while (repairAmount > 0 && used < right.getCount()) {
                    output.setDamageValue(output.getDamageValue() - repairAmount);
                    used++;
                    costUnits++;
                    repairAmount = Math.min(output.getDamageValue(), output.getMaxDamage() / 4);
                }
                repairMaterialCount = used;
                changed = used > 0;
            } else {
                boolean rightIsBook = right.has(DataComponents.STORED_ENCHANTMENTS);
                if (!rightIsBook && (!output.is(right.getItem()) || !output.isDamageableItem())) {
                    return Operation.empty(STATUS_INVALID);
                }

                if (output.isDamageableItem() && !rightIsBook) {
                    int leftRemaining = left.getMaxDamage() - left.getDamageValue();
                    int rightRemaining = right.getMaxDamage() - right.getDamageValue();
                    int combinedRemaining = leftRemaining + rightRemaining + output.getMaxDamage() * 12 / 100;
                    int newDamage = output.getMaxDamage() - combinedRemaining;
                    if (newDamage < 0) {
                        newDamage = 0;
                    }
                    if (newDamage < output.getDamageValue()) {
                        output.setDamageValue(newDamage);
                        costUnits += 2;
                        changed = true;
                    }
                }

                EnchantmentMerge merge = mergeEnchantments(output, right, enchantments, rightIsBook);
                if (merge.invalid()) {
                    return Operation.empty(STATUS_INVALID);
                }
                costUnits += merge.costUnits();
                changed |= merge.changed();
                enchantmentChanged |= merge.changed();
            }
        }

        int renameCost = applyRename(left, output);
        if (renameCost > 0) {
            costUnits += renameCost;
            changed = true;
        }

        if (!changed || costUnits <= 0) {
            return Operation.empty(STATUS_IDLE);
        }
        if (!right.isEmpty() && right.has(DataComponents.STORED_ENCHANTMENTS)
                && !EnchantmentHelper.canStoreEnchantments(output)) {
            return Operation.empty(STATUS_INVALID);
        }
        if (changed
                && SpiritVeinMainQuestManager.isRepairCommissionItem(left)
                && output.isDamageableItem()
                && output.getDamageValue() <= 0) {
            SpiritVeinMainQuestManager.markRepairCommissionRepaired(output);
        }

        int repairCost = output.getOrDefault(DataComponents.REPAIR_COST, 0);
        if (repairCost < right.getOrDefault(DataComponents.REPAIR_COST, 0)) {
            repairCost = right.getOrDefault(DataComponents.REPAIR_COST, 0);
        }
        if (renameCost != costUnits || renameCost == 0) {
            repairCost = AnvilMenu.calculateIncreasedRepairCost(repairCost);
        }
        output.set(DataComponents.REPAIR_COST, repairCost);
        EnchantmentHelper.setEnchantments(output, enchantments.toImmutable());

        int clampedCost = (int) Math.clamp(priorRepairCost + costUnits, 1L, Integer.MAX_VALUE);
        int requiredEnergy = BASE_ENERGY_COST + clampedCost * ENERGY_COST_PER_UNIT;
        int requiredStabilizing = enchantmentChanged ? stabilizingRequired(clampedCost) : 0;
        int requiredHighPurity = enchantmentChanged ? highPurityRequired(clampedCost) : 0;
        int currentStatus = materialSatisfied(requiredStabilizing, requiredHighPurity)
                ? energySatisfied(requiredEnergy) ? STATUS_READY : STATUS_MISSING_ENERGY
                : STATUS_MISSING_MATERIAL;

        return new Operation(output, currentStatus, clampedCost, requiredEnergy, repairMaterialCount,
                requiredStabilizing, requiredHighPurity);
    }

    private EnchantmentMerge mergeEnchantments(ItemStack output, ItemStack right,
                                               ItemEnchantments.Mutable enchantments, boolean rightIsBook) {
        ItemEnchantments rightEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(right);
        boolean acceptedAny = false;
        boolean rejectedAny = false;
        int cost = 0;

        for (Entry<Holder<Enchantment>> entry : rightEnchantments.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            int currentLevel = enchantments.getLevel(holder);
            int mergedLevel = entry.getIntValue();
            mergedLevel = currentLevel == mergedLevel ? mergedLevel + 1 : Math.max(mergedLevel, currentLevel);
            Enchantment enchantment = holder.value();
            boolean compatible = output.supportsEnchantment(holder) || player.getAbilities().instabuild;

            for (Holder<Enchantment> existing : enchantments.keySet()) {
                if (!existing.equals(holder) && !Enchantment.areCompatible(holder, existing)) {
                    compatible = false;
                    cost++;
                }
            }

            if (!compatible) {
                rejectedAny = true;
                continue;
            }

            acceptedAny = true;
            if (mergedLevel > enchantment.getMaxLevel()) {
                mergedLevel = enchantment.getMaxLevel();
            }
            enchantments.set(holder, mergedLevel);
            int anvilCost = enchantment.getAnvilCost();
            if (rightIsBook) {
                anvilCost = Math.max(1, anvilCost / 2);
            }
            cost += anvilCost * mergedLevel;
            if (output.getCount() > 1) {
                cost = Math.max(cost, 40);
            }
        }

        if (rejectedAny && !acceptedAny) {
            return EnchantmentMerge.failure();
        }
        return new EnchantmentMerge(acceptedAny, false, cost);
    }

    private int applyRename(ItemStack left, ItemStack output) {
        if (itemName != null && !StringUtil.isBlank(itemName)) {
            if (!itemName.equals(left.getHoverName().getString())) {
                output.set(DataComponents.CUSTOM_NAME, Component.literal(itemName));
                return 1;
            }
        } else if (left.has(DataComponents.CUSTOM_NAME)) {
            output.remove(DataComponents.CUSTOM_NAME);
            return 1;
        }
        return 0;
    }

    private static int fuelOnlyRepairCost(ItemStack stack) {
        if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
            return 0;
        }
        double damageRatio = (double) stack.getDamageValue() / stack.getMaxDamage();
        return Math.max(1, (int) Math.ceil(damageRatio * 12.0D));
    }

    private static int stabilizingRequired(int costUnits) {
        if (costUnits >= 40) {
            return 4;
        }
        if (costUnits >= 20) {
            return 2;
        }
        return 1;
    }

    private static int highPurityRequired(int costUnits) {
        if (costUnits >= 40) {
            return 2;
        }
        return costUnits >= 25 ? 1 : 0;
    }

    private boolean materialSatisfied(int stabilizing, int highPurity) {
        return container.getItem(SpiritForgingAnvilBlockEntity.SLOT_STABILIZING).getCount() >= stabilizing
                && container.getItem(SpiritForgingAnvilBlockEntity.SLOT_HIGH_PURITY).getCount() >= highPurity;
    }

    private boolean energySatisfied(int requiredEnergy) {
        return blockEntity == null || blockEntity.hasAvailableEnergy(requiredEnergy);
    }

    public boolean setItemName(String name) {
        String filtered = validateName(name);
        if (filtered != null && !filtered.equals(itemName)) {
            itemName = filtered;
            createResult();
            return true;
        }
        return false;
    }

    @Nullable
    private static String validateName(String name) {
        String filtered = StringUtil.filterText(name);
        return filtered.length() <= 50 ? filtered : null;
    }

    private boolean takeResult(Player player, ItemStack result) {
        if (result.isEmpty() || status.get() != STATUS_READY) {
            return false;
        }
        if (blockEntity != null && !blockEntity.consumeEnergy(energyCost.get())) {
            status.set(STATUS_MISSING_ENERGY);
            return false;
        }

        shrinkSlot(SpiritForgingAnvilBlockEntity.SLOT_STABILIZING, stabilizingCost.get());
        shrinkSlot(SpiritForgingAnvilBlockEntity.SLOT_HIGH_PURITY, highPurityCost.get());
        container.setItem(SpiritForgingAnvilBlockEntity.SLOT_LEFT, ItemStack.EMPTY);
        if (repairMaterialCost.get() > 0) {
            shrinkSlot(SpiritForgingAnvilBlockEntity.SLOT_RIGHT, repairMaterialCost.get());
        } else {
            container.setItem(SpiritForgingAnvilBlockEntity.SLOT_RIGHT, ItemStack.EMPTY);
        }
        container.setChanged();
        if (player instanceof ServerPlayer serverPlayer
                && SpiritVeinMainQuestManager.isRepairedRepairCommissionItem(result)) {
            SpiritVeinMainQuestManager.recordRepairCommissionRepaired(serverPlayer);
        }
        createResult();
        return true;
    }

    private void shrinkSlot(int slot, int amount) {
        if (amount <= 0) {
            return;
        }
        ItemStack stack = container.getItem(slot);
        stack.shrink(amount);
        if (stack.isEmpty()) {
            container.setItem(slot, ItemStack.EMPTY);
        } else {
            container.setItem(slot, stack);
        }
    }

    public int status() {
        return status.get();
    }

    public int energyCost() {
        return energyCost.get();
    }

    public int vanillaCost() {
        return vanillaCost.get();
    }

    public int repairMaterialCost() {
        return repairMaterialCost.get();
    }

    public int stabilizingCost() {
        return stabilizingCost.get();
    }

    public int highPurityCost() {
        return highPurityCost.get();
    }

    public int fuelTicks() {
        return blockData.get(SpiritForgingAnvilBlockEntity.DATA_FUEL);
    }

    public int maxFuelTicks() {
        return blockData.get(SpiritForgingAnvilBlockEntity.DATA_MAX_FUEL);
    }

    public int fuelWidth(int width) {
        int maxFuel = maxFuelTicks();
        return maxFuel <= 0 ? 0 : Math.max(0, Math.min(width, fuelTicks() * width / maxFuel));
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide() || SpiritWorkshopAccess.isValid(blockEntity, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != SpiritWorkshopAccess.TEMPERING || !(player instanceof ServerPlayer)
                || !SpiritWorkshopAccess.isValid(blockEntity, player)) return false;
        return SpiritWorkshopAccess.openPage(blockEntity, player, new SimpleMenuProvider((id, inventory, owner) ->
                new SpiritTemperingMenu(id, inventory, blockEntity), blockEntity.getDisplayName()));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.mayPickup(player)) return ItemStack.EMPTY;
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index == SLOT_RESULT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
                slot.onQuickCraft(stack, result);
            } else if (index < PLAYER_INVENTORY_START) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (SpiritForgingAnvilBlockEntity.isFuel(stack)) {
                if (!moveItemStackTo(stack, SpiritForgingAnvilBlockEntity.SLOT_FUEL,
                        SpiritForgingAnvilBlockEntity.SLOT_FUEL + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (SpiritForgingAnvilBlockEntity.isStabilizingMaterial(stack)) {
                if (!moveItemStackTo(stack, SpiritForgingAnvilBlockEntity.SLOT_STABILIZING,
                        SpiritForgingAnvilBlockEntity.SLOT_STABILIZING + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (SpiritForgingAnvilBlockEntity.isHighPurityMaterial(stack)) {
                if (!moveItemStackTo(stack, SpiritForgingAnvilBlockEntity.SLOT_HIGH_PURITY,
                        SpiritForgingAnvilBlockEntity.SLOT_HIGH_PURITY + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, SpiritForgingAnvilBlockEntity.SLOT_LEFT,
                    SpiritForgingAnvilBlockEntity.SLOT_RIGHT + 1, false)) {
                if (index < HOTBAR_START) {
                    if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            // The source stack may be empty after shift-click. Charge against the taken result.
            slot.onTake(player, index == SLOT_RESULT ? result : stack);
        }
        return result;
    }

    private class OutputSlot extends Slot {
        OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.RESULT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return status.get() == STATUS_READY && !getItem().isEmpty();
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            SpiritForgingAnvilMenu.this.takeResult(player, stack);
            super.onTake(player, stack);
        }
    }

    private class ResultUpdatingSlot extends Slot {
        ResultUpdatingSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, slot == SpiritForgingAnvilBlockEntity.SLOT_FUEL ? Slot.Section.FUEL : Slot.Section.INPUT);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            SpiritForgingAnvilMenu.this.createResult();
        }
    }

    private class LeftInputSlot extends ResultUpdatingSlot {
        LeftInputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !SpiritForgingAnvilBlockEntity.isFuel(stack);
        }
    }

    private class RightInputSlot extends LeftInputSlot {
        RightInputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }
    }

    private class FuelSlot extends ResultUpdatingSlot {
        FuelSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SpiritForgingAnvilBlockEntity.isFuel(stack);
        }
    }

    private class StabilizingSlot extends ResultUpdatingSlot {
        StabilizingSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(ModItems.STABILIZING_POWDER.get());
        }
    }

    private class HighPuritySlot extends ResultUpdatingSlot {
        HighPuritySlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get());
        }
    }

    private record EnchantmentMerge(boolean changed, boolean invalid, int costUnits) {
        static EnchantmentMerge failure() {
            return new EnchantmentMerge(false, true, 0);
        }
    }

    private record Operation(ItemStack output, int status, int costUnits, int energyCost, int repairMaterialCost,
                             int stabilizingCost, int highPurityCost) {
        static Operation empty(int status) {
            return new Operation(ItemStack.EMPTY, status, 0, 0, 0, 0, 0);
        }
    }
}
