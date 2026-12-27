package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.menu.SpiritForgingAnvilMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritForgingAnvilBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SLOT_LEFT = 0;
    public static final int SLOT_RIGHT = 1;
    public static final int SLOT_FUEL = 2;
    public static final int SLOT_STABILIZING = 3;
    public static final int SLOT_HIGH_PURITY = 4;
    public static final int SLOT_COUNT = 5;

    public static final int DATA_FUEL = 0;
    public static final int DATA_MAX_FUEL = 1;
    public static final int DATA_COUNT = 2;

    private static final int[] INSERT_SLOTS = new int[]{
            SLOT_LEFT, SLOT_RIGHT, SLOT_FUEL, SLOT_STABILIZING, SLOT_HIGH_PURITY
    };

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int fuelTicks;
    private int maxFuelTicks;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_FUEL -> fuelTicks;
                case DATA_MAX_FUEL -> maxFuelTicks;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_FUEL -> fuelTicks = value;
                case DATA_MAX_FUEL -> maxFuelTicks = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SpiritForgingAnvilBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SPIRIT_FORGING_ANVIL.get(), pos, blockState);
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public static boolean isFuel(ItemStack stack) {
        return SpiritStoneItem.fuelTicks(stack) > 0;
    }

    public static boolean isStabilizingMaterial(ItemStack stack) {
        return stack.is(ModItems.STABILIZING_POWDER.get());
    }

    public static boolean isHighPurityMaterial(ItemStack stack) {
        return stack.is(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get());
    }

    public boolean hasAvailableEnergy(int costTicks) {
        return availableFuelTicks(true) >= costTicks;
    }

    public boolean consumeEnergy(int costTicks) {
        if (costTicks <= 0) {
            return true;
        }
        if (!hasAvailableEnergy(costTicks)) {
            return false;
        }

        int remaining = costTicks;
        while (fuelTicks < remaining) {
            ItemStack fuel = items.get(SLOT_FUEL);
            int burnTicks = SpiritStoneItem.fuelTicks(fuel);
            if (burnTicks <= 0) {
                break;
            }
            fuel.shrink(1);
            fuelTicks += burnTicks;
            maxFuelTicks = Math.max(maxFuelTicks, fuelTicks);
        }

        int internal = Math.min(fuelTicks, remaining);
        fuelTicks -= internal;
        remaining -= internal;

        if (remaining > 0 && level != null) {
            int shared = HubSpiritPoolSavedData.extractFuel(level, remaining);
            if (shared < remaining) {
                return false;
            }
            remaining -= shared;
        }

        if (fuelTicks <= 0 && items.get(SLOT_FUEL).isEmpty()) {
            maxFuelTicks = 0;
        }
        setChanged();
        return remaining <= 0;
    }

    private int availableFuelTicks(boolean includeSharedPool) {
        int total = fuelTicks;
        ItemStack fuel = items.get(SLOT_FUEL);
        int burnTicks = SpiritStoneItem.fuelTicks(fuel);
        if (burnTicks > 0) {
            total = safeAdd(total, burnTicks * fuel.getCount());
        }
        if (includeSharedPool && level instanceof ServerLevel serverLevel && ModDimensions.isRPGHub(serverLevel)) {
            HubSpiritPoolSavedData data = HubSpiritPoolSavedData.get(serverLevel);
            double multiplier = Math.max(0.05D, data.tier().fuelCostMultiplier(data.surplusActive()));
            total = safeAdd(total, (int) Math.floor(data.liquid() / multiplier));
        }
        return total;
    }

    private static int safeAdd(int first, int second) {
        long result = (long) first + second;
        return result > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0L, result);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_forging_anvil");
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
        return new SpiritForgingAnvilMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        fuelTicks = input.getIntOr("FuelTicks", 0);
        maxFuelTicks = input.getIntOr("MaxFuelTicks", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("FuelTicks", fuelTicks);
        output.putInt("MaxFuelTicks", maxFuelTicks);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_FUEL -> isFuel(stack);
            case SLOT_STABILIZING -> isStabilizingMaterial(stack);
            case SLOT_HIGH_PURITY -> isHighPurityMaterial(stack);
            default -> !isFuel(stack);
        };
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return INSERT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return false;
    }
}
