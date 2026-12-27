package com.yichede.yichederrpg.alchemy;

import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;

public final class SpiritFarmlandManager {
    private SpiritFarmlandManager() {
    }

    public static boolean convertFarmland(ServerLevel level, BlockPos pos, boolean effects) {
        if (!level.getBlockState(pos).is(Blocks.FARMLAND)) {
            return false;
        }

        level.setBlock(pos, ModBlocks.SPIRIT_FARMLAND.get().defaultBlockState()
                .setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
        if (effects) {
            level.sendParticles(ParticleTypes.ENCHANT,
                    pos.getX() + 0.5D, pos.getY() + 1.03D, pos.getZ() + 0.5D,
                    5, 0.24D, 0.08D, 0.24D, 0.012D);
        }
        return true;
    }

    public static boolean consumeSpiritFarmland(ServerLevel level, BlockPos pos, boolean effects) {
        if (!level.getBlockState(pos).is(ModBlocks.SPIRIT_FARMLAND.get())) {
            return false;
        }

        level.setBlock(pos, Blocks.FARMLAND.defaultBlockState()
                .setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
        if (effects) {
            level.sendParticles(ParticleTypes.ENCHANT,
                    pos.getX() + 0.5D, pos.getY() + 1.03D, pos.getZ() + 0.5D,
                    5, 0.24D, 0.08D, 0.24D, -0.006D);
        }
        return true;
    }

    public static int convertNearbyFarmland(ServerLevel level, BlockPos center, int radius, int yRange, int attempts, double chance) {
        if (radius <= 0 || attempts <= 0 || chance <= 0.0D) {
            return 0;
        }

        int converted = 0;
        int radiusSqr = radius * radius;
        int safeYRange = Math.max(0, yRange);
        for (int i = 0; i < attempts; i++) {
            int dx = level.getRandom().nextInt(radius * 2 + 1) - radius;
            int dz = level.getRandom().nextInt(radius * 2 + 1) - radius;
            if (dx * dx + dz * dz > radiusSqr) {
                continue;
            }
            int dy = safeYRange == 0 ? 0 : level.getRandom().nextInt(safeYRange * 2 + 1) - safeYRange;
            BlockPos pos = center.offset(dx, dy, dz);
            if (!level.hasChunkAt(pos) || level.getRandom().nextDouble() > chance) {
                continue;
            }
            if (convertFarmland(level, pos, true)) {
                converted++;
            }
        }
        return converted;
    }
}
