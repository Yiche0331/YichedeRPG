package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.blockentity.PsynergyTurretBlockEntity;
import com.yichede.yichederrpg.dimension.ModDimensions;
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
import net.minecraft.world.phys.Vec3;

@SuppressWarnings({"null", "MissingNullability"})
public class PsynergyTurretMenu extends AbstractContainerMenu {
    public static final int PLAYER_INVENTORY_START = PsynergyTurretBlockEntity.SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;

    private static final int PLAYER_INVENTORY_X = 8;
    private static final int PLAYER_INVENTORY_Y = 84;
    private static final int HOTBAR_Y = 142;

    private final Container container;
    private final ContainerData data;

    public PsynergyTurretMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PsynergyTurretBlockEntity.SLOT_COUNT),
                new SimpleContainerData(PsynergyTurretBlockEntity.DATA_COUNT));
    }

    public PsynergyTurretMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenuTypes.PSYNERGY_TURRET.get(), id);
        checkContainerSize(container, PsynergyTurretBlockEntity.SLOT_COUNT);
        checkContainerDataCount(data, PsynergyTurretBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new EnergySlot(container, PsynergyTurretBlockEntity.SLOT_ENERGY, 80, 34));
        addPlayerInventory(inventory);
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

    public int energy() {
        return data.get(PsynergyTurretBlockEntity.DATA_ENERGY);
    }

    public int maxEnergy() {
        return data.get(PsynergyTurretBlockEntity.DATA_MAX_ENERGY);
    }

    public int energyWidth(int width) {
        int max = maxEnergy();
        return max <= 0 ? 0 : Math.max(0, Math.min(width, energy() * width / max));
    }

    @Override
    public boolean stillValid(Player player) {
        if (container instanceof PsynergyTurretBlockEntity turret
                && player.level() != null
                && ModDimensions.isRPGHubMirror(player.level())) {
            return player.distanceToSqr(Vec3.atCenterOf(turret.getBlockPos())) <= 64.0D;
        }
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
                if (PsynergyTurretBlockEntity.isEnergySource(stack)) {
                    if (!moveItemStackTo(stack, PsynergyTurretBlockEntity.SLOT_ENERGY,
                            PsynergyTurretBlockEntity.SLOT_ENERGY + 1, false)) {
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

    private static class EnergySlot extends Slot {
        EnergySlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.FUEL);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return PsynergyTurretBlockEntity.isEnergySource(stack);
        }
    }
}
