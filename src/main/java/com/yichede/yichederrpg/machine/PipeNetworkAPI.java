package com.yichede.yichederrpg.machine;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

/** Server-thread access for pipe blocks. The graph and level caches belong to the workshop. */
public interface PipeNetworkAPI {
    static Optional<PipeNetworkAPI> current() {
        return RPGSystemAPI.getAPI(PipeNetworkAPI.class);
    }

    void tick(ServerLevel level, BlockPos pipe);
    void invalidate(ServerLevel level, BlockPos changed);
}
