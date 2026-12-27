package com.yichede.yichederrpg.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Real stack mutations with a controlled fuel source; no world or mod registry needed. */
public final class WorkshopServiceTest {
    private static final class Supply implements WorkshopEnergy {
        int pool;
        int requests;

        @Override public int fuelTicks(ItemStack stack) { return stack.is(Items.STICK) ? 400 : 0; }
        @Override public int availableFuelTicks(Level level) { return pool; }
        @Override public int liquid(ServerLevel hub) { throw new AssertionError("refill queried raw liquid"); }
        @Override public boolean consumeLiquid(ServerLevel hub, int millibuckets) {
            throw new AssertionError("refill spent raw liquid");
        }
        @Override public boolean canAdvance(Level level, BlockPos pos) { throw new AssertionError("refill changed cadence"); }
        @Override public int extractFuel(Level level, int maxTicks) {
            require(maxTicks == 200, "shared request changed");
            requests++;
            int amount = Math.min(maxTicks, pool);
            pool -= amount;
            return amount;
        }
    }

    public static void run() {
        var supply = new Supply();
        supply.pool = 207;
        var fuel = new ItemStack(Items.STICK, 2);
        var charge = supply.refill(null, fuel);
        require(charge.ticks() == 400 && !charge.shared() && fuel.getCount() == 1, "one stone per charge");
        require(supply.requests == 0 && supply.pool == 207, "local fuel takes precedence");
        var other = new ItemStack(Items.STONE, 2);
        charge = supply.refill(null, other);
        require(charge.ticks() == 200 && charge.shared() && other.getCount() == 2, "do not consume invalid fuel");
        charge = supply.refill(null, ItemStack.EMPTY);
        require(charge.ticks() == 7 && charge.shared(), "partial shared withdrawal");
        charge = supply.refill(null, ItemStack.EMPTY);
        require(charge.ticks() == 0 && !charge.shared() && supply.requests == 3, "empty pool / extractor default");
        require(new HubWorkshopEnergy().refill(null, other).ticks() == 0, "no world means no real shared fuel");
        System.out.println("PASS: workshop local-first fuel, shared limits, partial and empty supply (offline).");
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
