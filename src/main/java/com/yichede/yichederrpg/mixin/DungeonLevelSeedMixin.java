package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.dungeon.DungeonManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Change the constructor argument, never the world's registry, saved settings or global seed. */
@Mixin(MinecraftServer.class)
abstract class DungeonLevelSeedMixin {
    @ModifyArgs(method = "createLevels", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/server/level/ServerLevel;<init>(Lnet/minecraft/server/MinecraftServer;" +
            "Ljava/util/concurrent/Executor;Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;" +
            "Lnet/minecraft/world/level/storage/ServerLevelData;Lnet/minecraft/resources/ResourceKey;" +
            "Lnet/minecraft/world/level/dimension/LevelStem;Ljava/util/List;Z)V"), require = 2)
    private void yichederrpg$dungeonSeed(Args args) {
        LevelStem original = args.get(5);
        LevelStem scoped = DungeonManager.terrainStem(args.get(4), original);
        if (scoped != original) args.set(5, scoped);
    }
}
