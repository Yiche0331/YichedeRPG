package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModFluids;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSource;

/** Fluid rendering is registered separately from block/item models. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class SpiritFluidModels {
    private SpiritFluidModels() { }

    public static FluidModel.Unbaked spiritLiquidModel() {
        // Reuse vanilla animated water sprites with the project's jade spirit-liquid colour.
        return new FluidModel.Unbaked(
                new Material(Identifier.withDefaultNamespace("block/water_still"), true),
                new Material(Identifier.withDefaultNamespace("block/water_flow"), true),
                new Material(Identifier.withDefaultNamespace("block/water_overlay"), true),
                (FluidTintSource) state -> 0xFF66DCC8);
    }

    @SubscribeEvent
    public static void register(RegisterFluidModelsEvent event) {
        event.register(ModFluids.SPIRIT_LIQUID, spiritLiquidModel());
    }
}
