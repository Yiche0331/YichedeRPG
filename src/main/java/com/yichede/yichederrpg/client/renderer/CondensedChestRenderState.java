package com.yichede.yichederrpg.client.renderer;

import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;

public class CondensedChestRenderState extends ChestRenderState {
    StorageChestTier tier = StorageChestTier.QIANKUN_I;
    public int tintColor = 0xFFFFFFFF;
}
