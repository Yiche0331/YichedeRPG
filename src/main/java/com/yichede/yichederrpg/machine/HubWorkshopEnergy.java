package com.yichede.yichederrpg.machine;

import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Keeps raid penalties and shared-pool data out of the machine implementations. */
final class HubWorkshopEnergy implements WorkshopEnergy {
    @Override
    public int availableFuelTicks(Level level) {
        return HubSpiritPoolSavedData.availableFuelTicks(level);
    }

    @Override
    public int extractFuel(Level level, int maxTicks) {
        return HubSpiritPoolSavedData.extractFuel(level, maxTicks);
    }

    @Override
    public boolean canAdvance(Level level, BlockPos pos) {
        return HubRaidManager.canAdvanceSpiritPoweredWork(level, pos);
    }

    @Override
    public int liquid(ServerLevel hub) {
        return HubSpiritPoolSavedData.get(hub).liquid();
    }

    @Override
    public boolean consumeLiquid(ServerLevel hub, int millibuckets) {
        return HubSpiritPoolSavedData.get(hub).consumeLiquid(hub, millibuckets);
    }
}
