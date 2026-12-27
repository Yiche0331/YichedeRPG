package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** World events share the dungeon loot ledger, but never own or mutate its receipt storage. */
public final class DungeonRewards {
    DungeonRewards() {}

    public UUID openScope(ServerLevel level) {
        return DungeonLootSavedData.get(level).allocateReceiptScope();
    }

    public boolean isClosed(ServerLevel level, UUID scope) {
        return DungeonLootSavedData.get(level).isReceiptScopeClosed(scope);
    }

    public boolean grantOnce(ServerLevel level, UUID player, UUID scope, List<ItemStack> rewards) {
        return DungeonLootSavedData.get(level).grantOnce(player, scope + "/world_boss", rewards);
    }

    /** Called on the server thread. Only the immutable path and scope cross the async boundary. */
    public CompletableFuture<Void> closeAndSave(ServerLevel level, UUID scope) {
        DungeonLootSavedData.get(level).retireReceipts(scope);
        var worldRoot = level.getServer().getWorldPath(LevelResource.ROOT);
        return RpgSavedDataBridge.overworldStorage(level).scheduleSave().thenRunAsync(() -> {
            try {
                SettlementDiskVerifier.requireClosedScope(worldRoot, DungeonLootSavedData.TYPE.id(), scope);
            } catch (IOException | RuntimeException failure) {
                throw new CompletionException(failure);
            }
        }, Util.ioPool());
    }

    public void markForRetry(ServerLevel level) {
        DungeonLootSavedData.get(level).setDirty();
    }
}
