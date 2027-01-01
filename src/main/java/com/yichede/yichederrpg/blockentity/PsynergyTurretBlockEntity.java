package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.machine.WorkshopEnergy;
import com.yichede.yichederrpg.menu.PsynergyTurretMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class PsynergyTurretBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SLOT_ENERGY = 0;
    public static final int SLOT_COUNT = 1;

    public static final int DATA_ENERGY = 0;
    public static final int DATA_MAX_ENERGY = 1;
    public static final int DATA_COUNT = 2;

    private static final int[] SLOTS = new int[]{SLOT_ENERGY};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int energy;
    private int maxEnergy;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY -> energy;
                case DATA_MAX_ENERGY -> maxEnergy;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_ENERGY -> energy = Math.max(0, value);
                case DATA_MAX_ENERGY -> maxEnergy = Math.max(0, value);
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public PsynergyTurretBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.PSYNERGY_TURRET.get(), pos, blockState);
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public static boolean isEnergySource(ItemStack stack) {
        return SpiritStoneItem.liquidValue(stack) > 0;
    }

    public boolean consumeEnergy(ServerLevel hub, int amount) {
        if (amount <= 0) {
            return true;
        }
        var supply = WorkshopEnergy.current().orElse(null);
        if (supply == null || availableEnergy(hub, supply) < amount) {
            return false;
        }
        int remaining = amount;
        while (energy < remaining) {
            ItemStack fuel = items.get(SLOT_ENERGY);
            int value = SpiritStoneItem.liquidValue(fuel);
            if (value <= 0) {
                break;
            }
            fuel.shrink(1);
            energy = safeAdd(energy, value);
            maxEnergy = Math.max(maxEnergy, energy);
        }

        int internal = Math.min(energy, remaining);
        energy -= internal;
        remaining -= internal;

        if (remaining > 0) {
            if (!supply.consumeLiquid(hub, remaining)) {
                return false;
            }
            remaining = 0;
        }
        if (energy <= 0 && items.get(SLOT_ENERGY).isEmpty()) {
            maxEnergy = 0;
        }
        setChanged();
        return remaining <= 0;
    }

    private int availableEnergy(ServerLevel hub, WorkshopEnergy supply) {
        return safeAdd(storedEnergy(), supply.liquid(hub));
    }

    /** Includes the fuel slot without converting or consuming it. */
    public int storedEnergy() {
        int total = energy;
        ItemStack source = items.get(SLOT_ENERGY);
        int value = SpiritStoneItem.liquidValue(source);
        if (value > 0) {
            total = safeAdd(total, value * source.getCount());
        }
        return total;
    }

    private static int safeAdd(int first, int second) {
        long result = (long) first + second;
        return result > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0L, result);
    }

    @Override
    protected Component getDefaultName() {
        return Component.literal("靈能弩塔");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new PsynergyTurretMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        energy = Math.max(0, input.getIntOr("Energy", 0));
        maxEnergy = Math.max(0, input.getIntOr("MaxEnergy", 0));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Energy", energy);
        output.putInt("MaxEnergy", maxEnergy);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_ENERGY && isEnergySource(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return true;
    }
}
