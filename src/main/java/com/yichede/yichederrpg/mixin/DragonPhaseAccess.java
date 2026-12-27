package com.yichede.yichederrpg.mixin;

import net.minecraft.world.entity.boss.enderdragon.phases.DragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhaseManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Per-entity cache, not the global phase registry. Only used by managed server-side nests. */
@Mixin(EnderDragonPhaseManager.class)
public interface DragonPhaseAccess {
    @Accessor("phases")
    DragonPhaseInstance[] yichederrpg$phases();
}
