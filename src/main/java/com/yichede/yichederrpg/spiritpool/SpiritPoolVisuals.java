package com.yichede.yichederrpg.spiritpool;

import com.yichede.yichederrpg.block.SpiritPoolLiquidBlock;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class SpiritPoolVisuals {
    private SpiritPoolVisuals() {
    }

    public static void update(ServerLevel level) {
        if (!ModDimensions.isRPGHub(level)) {
            return;
        }

        BlockPos core = HubIslandGenerator.getSpiritPoolCorePos();
        // The pool straddles four chunks. A remote turret withdrawal must not synchronously
        // load its neighbours. The active core already retries the whole surface every 40 ticks.
        if (!level.hasChunksAt(core.offset(-4, 0, -4), core.offset(4, 0, 4))) {
            return;
        }

        HubSpiritPoolSavedData data = HubSpiritPoolSavedData.get(level);
        int levelValue = fillLevel(data.liquid(), data.capacity());
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                BlockPos pos = core.offset(dx, 1, dz);
                if (level.getBlockEntity(pos) instanceof Container) {
                    continue;
                }
                if (levelValue < 0) {
                    if (level.getBlockState(pos).is(ModBlocks.SPIRIT_POOL_LIQUID.get())) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
                    }
                } else {
                    BlockState desired = ModBlocks.SPIRIT_POOL_LIQUID.get().defaultBlockState()
                            .setValue(SpiritPoolLiquidBlock.LEVEL, levelValue);
                    if (!level.getBlockState(pos).is(desired.getBlock())
                            || level.getBlockState(pos).getValue(SpiritPoolLiquidBlock.LEVEL) != levelValue) {
                        level.setBlock(pos, desired, Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
                    }
                }
            }
        }
    }

    private static int fillLevel(int liquid, int capacity) {
        if (liquid <= 0 || capacity <= 0) {
            return -1;
        }
        double ratio = Math.max(0.0D, Math.min(1.0D, (double) liquid / capacity));
        return Math.max(0, Math.min(7, (int) Math.ceil(ratio * 8.0D) - 1));
    }
}
