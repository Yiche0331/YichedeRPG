package com.yichede.yichederrpg.registry;

import com.mojang.serialization.MapCodec;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.dimension.HubChunkGenerator;
import com.yichede.yichederrpg.dungeon.ArenaChunkGenerator;
import com.yichede.yichederrpg.dungeon.DungeonChunkGenerator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDungeonGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, YiCheDeRPG.MOD_ID);
    static {
        GENERATORS.register("bounded_dungeon", () -> DungeonChunkGenerator.CODEC);
        GENERATORS.register("arena_dungeon", () -> ArenaChunkGenerator.CODEC);
        GENERATORS.register("hub_island", () -> HubChunkGenerator.CODEC);
    }
    private ModDungeonGenerators() {}
}
