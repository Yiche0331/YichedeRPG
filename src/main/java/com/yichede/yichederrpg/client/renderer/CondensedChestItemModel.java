package com.yichede.yichederrpg.client.renderer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.client.renderer.special.ChestSpecialRenderer;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.level.block.state.properties.ChestType;

/** Inventory and held items bake the very same closed single rig as the block renderer. */
public record CondensedChestItemModel(StorageChestTier tier) implements NoDataSpecialModelRenderer.Unbaked {
    public static final MapCodec<CondensedChestItemModel> MAP_CODEC = Codec.STRING.comapFlatMap(id -> {
        var tier = StorageChestTier.byId(id);
        return tier == null ? DataResult.<StorageChestTier>error(() -> "Unknown storage chest: " + id)
                : DataResult.success(tier);
    }, StorageChestTier::id).fieldOf("tier").xmap(CondensedChestItemModel::new, CondensedChestItemModel::tier);

    @Override
    public MapCodec<CondensedChestItemModel> type() {
        return MAP_CODEC;
    }

    @Override
    public ChestSpecialRenderer bake(SpecialModelRenderer.BakingContext context) {
        return new ChestSpecialRenderer(context.sprites(), CondensedChestModels.bake(tier, ChestType.SINGLE),
                CondensedChestModels.sprite(tier), 0.0F);
    }
}
