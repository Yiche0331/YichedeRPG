package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

@SuppressWarnings({"null", "MissingNullability"})
public class HubRaidCoreBlockEntity extends BlockEntity {
    public HubRaidCoreBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.HUB_RAID_CORE.get(), pos, blockState);
    }
}
