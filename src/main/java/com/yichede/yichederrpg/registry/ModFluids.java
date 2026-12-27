package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFluids {
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, YiCheDeRPG.MOD_ID);

    // 26.4.1 stores source and flowing levels in a single fluid's states.
    // The tank-only fluid has no placeable LiquidBlock.
    public static final DeferredHolder<Fluid, Fluid> SPIRIT_LIQUID =
            FLUIDS.register("spirit_liquid", () -> new BaseFlowingFluid(
                    Fluid.Properties.of().descriptionId("fluid.yichederrpg.spirit_liquid"), null) {
                @Override protected int getSlopeFindDistance(LevelReader level) { return 2; }
                @Override protected int getDropOff(LevelReader level) { return 2; }
                @Override public int getTickDelay(LevelReader level) { return 10; }
            });

    private ModFluids() {}
}
