package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.equipment.ElytraFusionHelper;
import com.yichede.yichederrpg.item.HerbStorageItem;
import com.yichede.yichederrpg.item.PillFormulaStorageItem;
import com.yichede.yichederrpg.item.SpaceRingItem;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class RefineMasterMenu extends AbstractContainerMenu {

    public static final int SLOT_EQUIPMENT = 0;
    public static final int SLOT_BLESSING = 1;
    public static final int SLOT_PROTECTION = 2;
    public static final int SLOT_COUNT = SLOT_PROTECTION + 1;

    public static final int RESULT_NONE = 0;
    public static final int RESULT_SUCCESS = 1;
    public static final int RESULT_FAILED = 2;

    private final SimpleContainer refineInventory;
    private int lastResult = RESULT_NONE;
    private int lastResultLevel = 0;

    public RefineMasterMenu(int id, Inventory inventory) {
        super(ModMenuTypes.REFINE_MASTER.get(), id);
        this.refineInventory = new SimpleContainer(SLOT_COUNT);
        this.refineInventory.startOpen(inventory.player);

        final int yRow = 48;
        final int xEquip = 24;
        final int xBless = 60;
        final int xProt = 78;

        addSlot(new Slot(this.refineInventory, SLOT_EQUIPMENT, xEquip, yRow, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RPGSystemAPI.getRefineAPI()
                        .map(api -> api.canRefine(stack))
                        .orElse(false)
                        || ElytraFusionHelper.isFusionTarget(stack)
                        || isStorageRing(stack);
            }
        });
        addSlot(new Slot(this.refineInventory, SLOT_BLESSING, xBless, yRow, Slot.Section.SECOND_INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RPGSystemAPI.getRefineAPI().map(api -> api.isBlessingScroll(stack)).orElse(false)
                        || RPGSystemAPI.getRefineAPI().map(api -> api.canRefine(stack)).orElse(false)
                        || stack.is(Items.ELYTRA);
            }
        });
        addSlot(new Slot(this.refineInventory, SLOT_PROTECTION, xProt, yRow, Slot.Section.SECOND_INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RPGSystemAPI.getRefineAPI().map(api -> api.isProtectionScroll(stack)).orElse(false)
                        || stack.is(ModItems.REFINE_TRANSFER_SCROLL.get());
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return lastResult;
            }

            @Override
            public void set(int value) {
                lastResult = value;
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return lastResultLevel;
            }

            @Override
            public void set(int value) {
                lastResultLevel = value;
            }
        });

        layoutPlayerInventory(inventory, 8, 84);
        addSpaceRingSidebar(inventory, 184, 84);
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
        return refineInventory.getItem(SLOT_EQUIPMENT);
    }

    public ItemStack getBlessingStack() {
        return refineInventory.getItem(SLOT_BLESSING);
    }

    public ItemStack getFusionElytraStack() {
        return refineInventory.getItem(SLOT_BLESSING);
    }

    public ItemStack getProtectionStack() {
        return refineInventory.getItem(SLOT_PROTECTION);
    }

    public ItemStack getTransferSourceStack() {
        return refineInventory.getItem(SLOT_EQUIPMENT);
    }

    public ItemStack getTransferTargetStack() {
        return refineInventory.getItem(SLOT_BLESSING);
    }

    public ItemStack getTransferScrollStack() {
        return refineInventory.getItem(SLOT_PROTECTION);
    }

    public void markEquipmentChanged() {
        refineInventory.setChanged();
        getSlot(SLOT_EQUIPMENT).setChanged();
        broadcastChanges();
    }

    public void markTransferChanged() {
        refineInventory.setChanged();
        getSlot(SLOT_EQUIPMENT).setChanged();
        getSlot(SLOT_BLESSING).setChanged();
        broadcastChanges();
    }

    public void consumeScrolls(boolean usedBlessing, boolean usedProtection) {
        if (usedBlessing) {
            refineInventory.removeItem(SLOT_BLESSING, 1);
        }
        if (usedProtection) {
            refineInventory.removeItem(SLOT_PROTECTION, 1);
        }
        refineInventory.setChanged();
        broadcastChanges();
    }

    public void consumeFusionElytra() {
        refineInventory.removeItem(SLOT_BLESSING, 1);
        refineInventory.setChanged();
        broadcastChanges();
    }

    public void consumeTransferScroll() {
        refineInventory.removeItem(SLOT_PROTECTION, 1);
        refineInventory.setChanged();
        broadcastChanges();
    }

    public void setLastResult(int result, int level) {
        this.lastResult = result;
        this.lastResultLevel = level;
        broadcastChanges();
    }

    public int getLastResult() {
        return lastResult;
    }

    public int getLastResultLevel() {
        return lastResultLevel;
    }

    public double getTargetSuccessRate() {
        ItemStack equipment = getEquipmentStack();
        if (equipment.isEmpty()) {
            return 0;
        }
        return RPGSystemAPI.getRefineAPI()
                .map(api -> {
                    if (!api.canRefine(equipment)) {
                        return 0.0;
                    }
                    int targetLevel = api.getRefineLevel(equipment) + 1;
                    if (targetLevel > api.getMaxRefineLevel()) {
                        return 0.0;
                    }
                    double rate = api.getSuccessRate(equipment, targetLevel);
                    if (api.isBlessingScroll(getBlessingStack())) {
                        rate = Math.min(100.0, rate + 10.0);
                    }
                    return rate;
                })
                .orElse(0.0);
    }

    public boolean isHerbStorageUpgradeReady() {
        ItemStack stack = getEquipmentStack();
        return isStorageRing(stack) && getStorageTier(stack) < getStorageMaxTier(stack);
    }

    public int getHerbStorageTier() {
        return getStorageTier(getEquipmentStack());
    }

    public int getHerbStorageSlotCount() {
        ItemStack stack = getEquipmentStack();
        if (!isStorageRing(stack)) {
            return 0;
        }
        return getStorageSlotCount(stack, getStorageTier(stack));
    }

    public int getHerbStorageNextSlotCount() {
        ItemStack stack = getEquipmentStack();
        int tier = getStorageTier(stack);
        if (!isStorageRing(stack) || tier >= getStorageMaxTier(stack)) {
            return 0;
        }
        return getStorageSlotCount(stack, tier + 1);
    }

    public int getHerbStorageUpgradeCost() {
        ItemStack stack = getEquipmentStack();
        if (!isStorageRing(stack)) {
            return 0;
        }
        return stack.is(ModItems.ALCHEMY_STORAGE_RING.get())
                ? PillFormulaStorageItem.getUpgradeCostForNextTier(PillFormulaStorageItem.getTier(stack))
                : stack.is(ModItems.SPACE_RING.get())
                ? SpaceRingItem.getUpgradeCostForNextTier(SpaceRingItem.getTier(stack))
                : HerbStorageItem.getUpgradeCostForNextTier(HerbStorageItem.getTier(stack));
    }

    public int getHerbStorageSuccessRate() {
        ItemStack stack = getEquipmentStack();
        if (!isStorageRing(stack)) {
            return 0;
        }
        return stack.is(ModItems.ALCHEMY_STORAGE_RING.get())
                ? PillFormulaStorageItem.getUpgradeSuccessRateForNextTier(PillFormulaStorageItem.getTier(stack))
                : stack.is(ModItems.SPACE_RING.get())
                ? SpaceRingItem.getUpgradeSuccessRateForNextTier(SpaceRingItem.getTier(stack))
                : HerbStorageItem.getUpgradeSuccessRateForNextTier(HerbStorageItem.getTier(stack));
    }

    public boolean isStorageRingInserted() {
        return isStorageRing(getEquipmentStack());
    }

    public boolean isStorageRingMaxTier() {
        ItemStack stack = getEquipmentStack();
        return isStorageRing(stack) && getStorageTier(stack) >= getStorageMaxTier(stack);
    }

    private static boolean isStorageRing(ItemStack stack) {
        return stack.is(ModItems.SPIRIT_HERB_RING.get())
                || stack.is(ModItems.ALCHEMY_STORAGE_RING.get())
                || stack.is(ModItems.SPACE_RING.get());
    }

    private static int getStorageTier(ItemStack stack) {
        if (stack.is(ModItems.ALCHEMY_STORAGE_RING.get())) {
            return PillFormulaStorageItem.getTier(stack);
        }
        if (stack.is(ModItems.SPACE_RING.get())) {
            return SpaceRingItem.getTier(stack);
        }
        if (stack.is(ModItems.SPIRIT_HERB_RING.get())) {
            return HerbStorageItem.getTier(stack);
        }
        return 0;
    }

    private static int getStorageSlotCount(ItemStack stack, int tier) {
        return stack.is(ModItems.ALCHEMY_STORAGE_RING.get())
                ? PillFormulaStorageItem.getSlotCountForTier(tier)
                : stack.is(ModItems.SPACE_RING.get())
                ? SpaceRingItem.getSlotCountForTier(tier)
                : HerbStorageItem.getSlotCountForTier(tier);
    }

    private static int getStorageMaxTier(ItemStack stack) {
        return stack.is(ModItems.ALCHEMY_STORAGE_RING.get())
                ? PillFormulaStorageItem.MAX_TIER
                : stack.is(ModItems.SPACE_RING.get())
                ? SpaceRingItem.MAX_TIER
                : HerbStorageItem.MAX_TIER;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        returnOrDrop(player, SLOT_EQUIPMENT);
        returnOrDrop(player, SLOT_BLESSING);
        returnOrDrop(player, SLOT_PROTECTION);
    }

    private void returnOrDrop(Player player, int slot) {
        ItemStack stack = refineInventory.removeItemNoUpdate(slot);
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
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
