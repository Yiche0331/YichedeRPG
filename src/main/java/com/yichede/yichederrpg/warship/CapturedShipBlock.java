package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

public record CapturedShipBlock(BlockPos worldPos, BlockPos localPos, BlockState state, CompoundTag blockEntityTag) {
    public boolean hasBlockEntity() {
        return blockEntityTag != null && !blockEntityTag.isEmpty();
    }
}
