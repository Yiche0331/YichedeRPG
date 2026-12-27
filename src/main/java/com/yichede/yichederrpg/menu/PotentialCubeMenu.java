package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.equipment.potential.PotentialSystem;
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

public class PotentialCubeMenu extends AbstractContainerMenu {
    public static final int SLOT_EQUIPMENT = 0;
    public static final int SLOT_CUBE = 1;
    public static final int SLOT_COUNT = 2;

    private final SimpleContainer inventory;

    public PotentialCubeMenu(int id, Inventory playerInventory) {
        super(ModMenuTypes.POTENTIAL_CUBE.get(), id);
        this.inventory = new SimpleContainer(SLOT_COUNT);
        this.inventory.startOpen(playerInventory.player);

        addSlot(new Slot(this.inventory, SLOT_EQUIPMENT, 34, 39, Slot.Section.INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return PotentialSystem.isValidEquipment(stack);
            }
        });
        addSlot(new Slot(this.inventory, SLOT_CUBE, 86, 39, Slot.Section.SECOND_INPUT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return PotentialSystem.getCubeType(stack).isPresent();
            }
        });

        layoutPlayerInventory(playerInventory, 38, 88);
        addSpaceRingSidebar(playerInventory, 246, 88);
    }

    public ItemStack getEquipmentStack() {
        return inventory.getItem(SLOT_EQUIPMENT);
    }

    public ItemStack getCubeStack() {
        return inventory.getItem(SLOT_CUBE);
    }

    public boolean canRoll() {
        return PotentialSystem.isValidEquipment(getEquipmentStack())
                && PotentialSystem.getCubeType(getCubeStack()).isPresent();
    }

    public static List<Component> getPreviewLines(ItemStack stack) {
        if (stack.isEmpty()) {
            return List.of(Component.translatable("tooltip.yichederrpg.potential.empty"));
        }
        if (!PotentialSystem.isValidEquipment(stack)) {
            return List.of(Component.translatable("message.yichederrpg.potential.invalid_equipment"));
        }
        return new ArrayList<>(PotentialSystem.buildTooltip(stack));
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack stack = inventory.removeItemNoUpdate(i);
            if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index >= SLOT_COUNT) {
                if (PotentialSystem.isValidEquipment(stack)) {
                    if (!moveItemStackTo(stack, SLOT_EQUIPMENT, SLOT_EQUIPMENT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (PotentialSystem.getCubeType(stack).isPresent()) {
                    if (!moveItemStackTo(stack, SLOT_CUBE, SLOT_CUBE + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (!moveItemStackTo(stack, SLOT_COUNT, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, SLOT_COUNT, this.slots.size(), true)) {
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

    private void layoutPlayerInventory(Inventory playerInventory, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, left + column * 18, top + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, left + column * 18, top + 58, Slot.Section.HOTBAR));
        }
    }

    private void addSpaceRingSidebar(Inventory playerInventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(playerInventory.player, left, top)) {
            addSlot(slot);
        }
    }
}
