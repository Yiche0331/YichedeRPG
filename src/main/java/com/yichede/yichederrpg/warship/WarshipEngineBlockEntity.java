package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class WarshipEngineBlockEntity extends BlockEntity {
    private final NonNullList<ItemStack> fuel = NonNullList.withSize(1, ItemStack.EMPTY);

    public WarshipEngineBlockEntity(BlockPos pos, BlockState state) {
        super(WarshipContent.ENGINE_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean hasFuel() {
        return SpiritStoneItem.fuelTicks(fuel.getFirst()) > 0;
    }

    public int storedFuelTicks() {
        return SpiritStoneItem.fuelTicks(fuel.getFirst()) * fuel.getFirst().getCount();
    }

    public boolean insertOne(ItemStack held) {
        if (SpiritStoneItem.fuelTicks(held) <= 0) {
            return false;
        }
        ItemStack current = fuel.getFirst();
        if (!current.isEmpty() && (!ItemStack.isSameItemSameComponents(current, held)
                || current.getCount() >= current.getMaxStackSize())) {
            return false;
        }
        if (current.isEmpty()) {
            fuel.set(0, held.copyWithCount(1));
        } else {
            current.grow(1);
        }
        held.shrink(1);
        setChanged();
        return true;
    }

    public ItemStack extractAll() {
        ItemStack result = fuel.getFirst();
        fuel.set(0, ItemStack.EMPTY);
        setChanged();
        return result;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, fuel);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, fuel);
    }
}
