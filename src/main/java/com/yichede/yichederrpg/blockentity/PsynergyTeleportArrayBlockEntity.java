package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

@SuppressWarnings({"null", "MissingNullability"})
public class PsynergyTeleportArrayBlockEntity extends BlockEntity {
    private int energy;

    public PsynergyTeleportArrayBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.PSYNERGY_TELEPORT_ARRAY.get(), pos, blockState);
    }

    public int energy() {
        return energy;
    }

    public void addEnergy(int amount) {
        if (amount <= 0) {
            return;
        }
        long value = (long) energy + amount;
        energy = value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
        setChanged();
    }

    public boolean consumeEnergy(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (energy < amount) {
            return false;
        }
        energy -= amount;
        setChanged();
        return true;
    }

    public Component displayName() {
        return Component.translatable("block.yichederrpg.psynergy_teleport_array");
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        energy = Math.max(0, input.getIntOr("Energy", 0));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Energy", energy);
    }
}
