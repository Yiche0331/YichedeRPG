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
    public static final int PRELOAD_TICKS = 60;

    /** Short-lived shared read-ahead; never remove another job's renewable encounter ticket. */
    public static final Supplier<TicketType> PRELOAD =
            TICKET_TYPES.register("terrain_preload", () -> new TicketType(PRELOAD_TICKS, TicketType.FLAG_LOADING));
    /** No persistence or dimension keep-alive. Only renewed while this fight has participants. */
    public static final int FLIGHT_RADIUS = 3;
    public static final Supplier<TicketType> DRAGON_FLIGHT =
            TICKET_TYPES.register("dragon_flight", ModTerrainTickets::newFlightTicket);
    public static TicketType newFlightTicket() {
        return new TicketType(60L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);
    }
    private ModTerrainTickets() {}
}
