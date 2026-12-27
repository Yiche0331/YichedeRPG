package com.yichede.yichederrpg.firearm.registry;

import com.mojang.serialization.Codec;
import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@SuppressWarnings("nullness")
public final class FirearmDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, YiCheDeRPG.MOD_ID);

    public static final Supplier<DataComponentType<Integer>> LOADED_AMMO = DATA_COMPONENTS.registerComponentType(
            "firearm_loaded_ammo",
            builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT));

    public static final Supplier<DataComponentType<String>> LOADED_AMMO_ID = DATA_COMPONENTS.registerComponentType(
            "firearm_loaded_ammo_id",
            builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    private FirearmDataComponents() {
    }
}
