package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

public record ShipBlockData(BlockPos localPos, BlockState state, CompoundTag blockEntityTag) {
}
