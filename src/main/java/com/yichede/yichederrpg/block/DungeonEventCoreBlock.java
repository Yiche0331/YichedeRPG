package com.yichede.yichederrpg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public class DungeonEventCoreBlock extends Block {
    public DungeonEventCoreBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.95D;
        double z = pos.getZ() + 0.5D;

        level.addParticle(ParticleTypes.END_ROD, x, y + 0.45D, z, 0.0D, 0.05D, 0.0D);
        if (random.nextInt(2) == 0) {
            level.addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    x + (random.nextDouble() - 0.5D) * 0.75D,
                    y + random.nextDouble() * 0.7D,
                    z + (random.nextDouble() - 0.5D) * 0.75D,
                    0.0D,
                    0.02D,
                    0.0D
            );
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(
                    ParticleTypes.GLOW,
                    x + (random.nextDouble() - 0.5D) * 0.9D,
                    y + 0.15D + random.nextDouble() * 0.8D,
                    z + (random.nextDouble() - 0.5D) * 0.9D,
                    0.0D,
                    0.01D,
                    0.0D
            );
        }
    }
}
