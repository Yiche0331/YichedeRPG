package com.yichede.yichederrpg.effect;

import com.yichede.yichederrpg.debug.RpgPerformance;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.packet.CombatVisualBatchPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import static com.yichede.yichederrpg.network.packet.CombatVisualBatchPacket.*;

/** Server thread only. Flush on the same tick, never aggregate across levels or tick boundaries. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class CombatVisuals {
    private static final Map<ServerLevel, List<Visual>> PENDING = new IdentityHashMap<>();

    private CombatVisuals() {}

    public static void trail(ServerLevel level, Vec3 start, Vec3 end) {
        enqueue(level, new Visual(TRAIL, start, end, 0));
    }

    public static void critical(ServerLevel level, Vec3 center) {
        enqueue(level, new Visual(CRIT, center, center, 0));
    }

    public static void turret(ServerLevel level, Vec3 start, Vec3 end, double ringY) {
        enqueue(level, new Visual(TURRET, start, end, ringY));
    }

    private static void enqueue(ServerLevel level, Visual event) {
        if (level.players().isEmpty()) return;
        var queue = PENDING.computeIfAbsent(level, ignored -> new ArrayList<>());
        queue.add(event);
        if (queue.size() == LIMIT) {
            PENDING.remove(level);
            broadcast(level, queue);
        }
    }

    private static void broadcast(ServerLevel level, List<Visual> queue) {
        try (var timing = RpgPerformance.VISUALS.sample()) {
            CombatVisualBatchPacket all = null;
            for (var player : level.players()) {
                Vec3 position = player.position();
                var visible = select(queue, position);
                if (visible.isEmpty()) continue;
                if (visible == queue) {
                    if (all == null) all = new CombatVisualBatchPacket(queue);
                    RpgNetworkBridge.sendToPlayer(player, all);
                } else {
                    RpgNetworkBridge.sendToPlayer(player, new CombatVisualBatchPacket(visible));
                }
            }
        }
    }

    /** Reuse the batch for nearby observers; allocate a subset only at range boundaries. */
    public static List<Visual> select(List<Visual> events, Vec3 position) {
        int first = 0;
        while (first < events.size() && !events.get(first).visible(position)) first++;
        if (first == events.size()) return List.of();
        int end = first + 1;
        while (end < events.size() && events.get(end).visible(position)) end++;
        if (first == 0 && end == events.size()) return events;
        var subset = new ArrayList<>(events.subList(first, end));
        for (int i = end + 1; i < events.size(); i++) {
            if (events.get(i).visible(position)) subset.add(events.get(i));
        }
        return subset;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void flush(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        var batches = new IdentityHashMap<>(PENDING);
        PENDING.clear();
        batches.forEach((level, batch) -> {
            if (event.getServer().getLevel(level.dimension()) == level) broadcast(level, batch);
        });
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) { PENDING.clear(); }
}
