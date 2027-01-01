package com.yichede.yichederrpg.dimension;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;

/** A single biome for an entire section. Do not use where biome blending is required. */
public record ConstantBiome(Holder<Biome> biome) implements BiomeResolver, NoiseBiomeResolver {
    @Override public Holder<Biome> getBiome(int x, int y, int z) { return biome; }
    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z) { return biome; }

    @Override public PalettedContainer<Holder<Biome>> fillSection(PalettedContainerRO<Holder<Biome>> old,
                                                                  int x, int y, int z) {
        return old.recreate(biome, 0);
    }
}
