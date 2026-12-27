package com.yichede.yichederrpg.machine;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** Shared fuel is measured in work ticks, not millibuckets. Machines own their local inventory. */
public interface WorkshopEnergy {
    int SHARED_FUEL_REQUEST_TICKS = 200;
    record Charge(int ticks, boolean shared) {
        private static final Charge EMPTY = new Charge(0, false);
    }

    static Optional<WorkshopEnergy> current() {
        return RPGSystemAPI.getAPI(WorkshopEnergy.class);
    }

    /** Read-only estimate, before any raid-specific limits on a single withdrawal. */
    int availableFuelTicks(Level level);
    int extractFuel(Level level, int maxTicks);
    boolean canAdvance(Level level, BlockPos pos);

    /** Direct pool access in millibuckets; no fuel-tick conversion or work-rate adjustment. */
    int liquid(ServerLevel hub);
    boolean consumeLiquid(ServerLevel hub, int millibuckets);

    default int fuelTicks(ItemStack stack) {
        return SpiritStoneItem.fuelTicks(stack);
    }

    /** Only called with an empty fuel buffer. A valid local stone always wins. */
    default Charge refill(Level level, ItemStack stack) {
        int ticks = fuelTicks(stack);
        if (ticks > 0) {
            stack.shrink(1);
            return new Charge(ticks, false);
        }
        int shared = extractFuel(level, SHARED_FUEL_REQUEST_TICKS);
        return shared > 0 ? new Charge(shared, true) : Charge.EMPTY;
    }
}
