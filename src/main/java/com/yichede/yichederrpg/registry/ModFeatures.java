package com.yichede.yichederrpg.registry;

import com.mojang.serialization.MapCodec;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.worldgen.ChaosFruitTreeFeature;
import com.yichede.yichederrpg.worldgen.WildHerbPatchFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModFeatures {
    public static final DeferredRegister<MapCodec<? extends Feature>> FEATURES =
            DeferredRegister.create(Registries.FEATURE_TYPE, YiCheDeRPG.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<WildHerbPatchFeature>> WILD_HERB_PATCH =
            FEATURES.register("wild_herb_patch", () -> WildHerbPatchFeature.CODEC);

    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<ChaosFruitTreeFeature>> CHAOS_FRUIT_TREE =
            FEATURES.register("chaos_fruit_tree", () -> ChaosFruitTreeFeature.CODEC);
}
