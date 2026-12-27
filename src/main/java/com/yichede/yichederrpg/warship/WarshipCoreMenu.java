package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.api.RemoteMenuAccess;
import com.yichede.yichederrpg.item.SpiritStoneItem;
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
public final class WarshipCoreMenu extends AbstractContainerMenu {
    public static final int BUTTON_PREVIEW = 0;
    public static final int BUTTON_CONFIRM = 1;
    public static final int BUTTON_RESCAN = 2;
    public static final int BUTTON_PRIORITY = 3;
    public static final int BUTTON_NAVIGATION = 4, BUTTON_PREVIOUS = 5, BUTTON_NEXT = 6;
    private int tab;
    private int reportIndex;
    public int tab() { return tab; }
    public void selectTab(int value) { tab = Math.max(0, Math.min(3, value)); }

    private static final int FUEL_END = WarshipCoreBlockEntity.MAX_FUEL_SLOTS;
    private static final int PLAYER_START = FUEL_END;
    private static final int PLAYER_END = PLAYER_START + 36;

    private final Container core;
    private final ContainerData data;

    public WarshipCoreMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(WarshipCoreBlockEntity.MAX_FUEL_SLOTS),
                new SimpleContainerData(WarshipCoreBlockEntity.DATA_COUNT));
    }

    public WarshipCoreMenu(int id, Inventory inventory, Container core, ContainerData data) {
        super(WarshipContent.CORE_MENU.get(), id);
        this.core = core;
        this.data = core instanceof WarshipCoreBlockEntity entity ? new ContainerData() {
            public int get(int index) {
                var report = entity.diagnostics().stream().filter(issue -> tab == 2
                        ? issue.layer() == WarshipScanResult.Layer.EQUIPMENT
                        : tab != 3 || issue.layer() != WarshipScanResult.Layer.EQUIPMENT).toList();
                if (index == WarshipCoreBlockEntity.DATA_REPORT_COUNT) return report.size();
                int selected = Math.max(0, Math.min(reportIndex, report.size() - 1));
                if (index == WarshipCoreBlockEntity.DATA_REPORT_INDEX) return selected;
                if (index >= WarshipCoreBlockEntity.DATA_REPORT_STATUS) {
                    if (report.isEmpty()) return -1;
                    var issue = report.get(selected);
                    var pos = issue.pos() == null ? net.minecraft.core.BlockPos.ZERO : issue.pos();
                    return switch (index) {
                        case WarshipCoreBlockEntity.DATA_REPORT_STATUS -> issue.status().ordinal();
                        case WarshipCoreBlockEntity.DATA_REPORT_LAYER -> issue.layer().ordinal();
                        case WarshipCoreBlockEntity.DATA_REPORT_X -> pos.getX();
                        case WarshipCoreBlockEntity.DATA_REPORT_Y -> pos.getY();
                        case WarshipCoreBlockEntity.DATA_REPORT_Z -> pos.getZ();
                        case WarshipCoreBlockEntity.DATA_REPORT_BLOCK -> issue.blockStateId();
                        default -> 0;
                    };
                }
                return data.get(index);
            }
            public void set(int index, int value) { data.set(index, value); }
            public int getCount() { return WarshipCoreBlockEntity.DATA_COUNT; }
        } : data;
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = col + row * 9;
                addSlot(new Slot(core, slotIndex, WarshipCoreLayout.SLOT_X + col * 18, WarshipCoreLayout.FUEL_Y + row * 18, Slot.Section.FUEL) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return tab == 1 && slotIndex < activeFuelSlots() && SpiritStoneItem.fuelTicks(stack) > 0;
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return tab == 1 && slotIndex < activeFuelSlots();
                    }

                    @Override
                    public boolean isActive() { return tab == 1 && slotIndex < activeFuelSlots(); }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, WarshipCoreLayout.SLOT_X + col * 18, WarshipCoreLayout.INVENTORY_Y + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, WarshipCoreLayout.SLOT_X + col * 18, WarshipCoreLayout.HOTBAR_Y, Slot.Section.HOTBAR));
        }
        addDataSlots(this.data);
    }

    public int fluidAmount() { return data.get(WarshipCoreBlockEntity.DATA_FLUID); }
    public int fluidCapacity() { return data.get(WarshipCoreBlockEntity.DATA_CAPACITY); }
    public int activeFuelSlots() { return data.get(WarshipCoreBlockEntity.DATA_ACTIVE_SLOTS); }
    public int tankCount() { return data.get(WarshipCoreBlockEntity.DATA_TANKS); }
    public int rackCount() { return data.get(WarshipCoreBlockEntity.DATA_RACKS); }
    public int priorityId() { return data.get(WarshipCoreBlockEntity.DATA_PRIORITY); }
    public int mass() { return data.get(WarshipCoreBlockEntity.DATA_MASS); }
    public int thrust() { return data.get(WarshipCoreBlockEntity.DATA_THRUST); }
    public int requiredThrust() { return data.get(WarshipCoreBlockEntity.DATA_REQUIRED_THRUST); }
    public int engines() { return data.get(WarshipCoreBlockEntity.DATA_ENGINES); }
    public int energy() { return data.get(WarshipCoreBlockEntity.DATA_ENERGY); }
    public int scanStatus() { return data.get(WarshipCoreBlockEntity.DATA_SCAN_STATUS); }
    public boolean hasIssue() { return data.get(WarshipCoreBlockEntity.DATA_HAS_ISSUE) != 0; }
    public int issueX() { return data.get(WarshipCoreBlockEntity.DATA_ISSUE_X); }
    public int issueY() { return data.get(WarshipCoreBlockEntity.DATA_ISSUE_Y); }
    public int issueZ() { return data.get(WarshipCoreBlockEntity.DATA_ISSUE_Z); }
    public int telemetry(int field) { return data.get(field); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(core instanceof WarshipCoreBlockEntity blockEntity)) {
            return false;
        }
        if (blockEntity.getLevel() != null
                && blockEntity.getLevel().dimension().equals(WarshipDimensions.MACHINE_SPACE)) {
            var remote = RemoteMenuAccess.current().orElse(null);
            if (remote == null || !remote.matches(player, blockEntity.getLevel(), blockEntity.getBlockPos())) return false;
        }
        if (!stillValid(player)) return false;
        if (id >= 10 && id <= 13) { selectTab(id - 10); return true; }
        return switch (id) {
            case BUTTON_PREVIOUS -> { reportIndex = Math.max(0, reportIndex - 1); yield true; }
            case BUTTON_NEXT -> { reportIndex = Math.min(Math.max(0, blockEntity.diagnostics().size() - 1), reportIndex + 1); yield true; }
            case BUTTON_NAVIGATION -> {
                var ship = WarshipAssemblyController.findAttachedShip(serverPlayer, blockEntity);
                yield ship != null && ship.canModify(player) && ship.toggleNavigation(serverPlayer);
            }
            case BUTTON_PREVIEW -> WarshipAssemblyController.preview(serverPlayer, blockEntity);
            case BUTTON_CONFIRM -> WarshipAssemblyController.confirm(serverPlayer, blockEntity);
            case BUTTON_RESCAN -> WarshipAssemblyController.rescanModules(serverPlayer, blockEntity);
            case BUTTON_PRIORITY -> {
                blockEntity.cycleFuelPriority();
                yield true;
            }
            default -> false;
        };
    }

    @Override
    public boolean stillValid(Player player) {
        return core.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (tab != 1 || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index >= PLAYER_START) {
            if (SpiritStoneItem.fuelTicks(stack) <= 0
                    || !moveItemStackTo(stack, 0, activeFuelSlots(), false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }
}
