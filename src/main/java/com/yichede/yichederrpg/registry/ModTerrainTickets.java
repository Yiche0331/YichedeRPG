package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.TicketType;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class ModTerrainTickets {
    public static final DeferredRegister<TicketType> TICKET_TYPES =
            DeferredRegister.create(Registries.TICKET_TYPE, YiCheDeRPG.MOD_ID);
    /** Loading only, never simulation or persistence. Expires promptly if a job stops renewing. */
    public static final Supplier<TicketType> ENCOUNTER_TERRAIN =
            TICKET_TYPES.register("encounter_terrain", () -> new TicketType(40L, TicketType.FLAG_LOADING));
    /** Short-lived shared read-ahead; never remove another job's renewable encounter ticket. */
    public static final Supplier<TicketType> PRELOAD =
            TICKET_TYPES.register("terrain_preload", () -> new TicketType(60L, TicketType.FLAG_LOADING));
    private ModTerrainTickets() {}
}
