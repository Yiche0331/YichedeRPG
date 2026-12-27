package com.yichede.yichederrpg.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import javax.annotation.Nullable;

@Mixin(ServerLevel.class)
public interface ServerLevelMixin {

    @Accessor("dragonFight")
    @Nullable
    EnderDragonFight getDragonFight();

    @Accessor("dragonFight")
    void setDragonFight(@Nullable EnderDragonFight dragonFight);

}
