package com.yichede.yichederrpg.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(MinecraftServer.class)
public interface MinecraftServerAccessor {
    /** Only the idle countdown; never change the configured server pause policy. */
    @Accessor("emptyTicks")
    void yichederrpg$setEmptyTicks(int ticks);

    @Accessor("levels")
    Map<ResourceKey<Level>, ServerLevel> getLevels();

    @Accessor("storageSource")
    net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess getStorageSource();

    @Accessor("executor")
    java.util.concurrent.Executor getExecutor();
}
