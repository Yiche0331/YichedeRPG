package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dimension.TeleportManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/** The overworld event owns the entrance and timer, not the instance registry or player transfer. */
public final class AncientCaveInstances {
    AncientCaveInstances() {}

    public Optional<UUID> prepare(ServerPlayer leader, Collection<UUID> entrants) {
        return DungeonManager.enterAncientCaveEvent(leader, entrants);
    }

    public boolean join(ServerPlayer player, UUID instanceId) {
        return DungeonManager.joinAncientCaveInstance(player, instanceId);
    }

    public void discardStale(ServerLevel overworld, UUID instanceId) {
        DungeonEncounterManager.clearInstance(instanceId);
        DungeonSavedData.get(overworld).removeInstance(instanceId);
    }

    public void finish(ServerLevel overworld, UUID instanceId, Consumer<ServerPlayer> beforeReturn) {
        DungeonSavedData registry = DungeonSavedData.get(overworld);
        var info = registry.getInstances().get(instanceId);
        if (info == null) return;
        ServerLevel level = overworld.getServer().getLevel(DungeonManager.levelKey(info));
        if (level == null) {
            registry.removeInstance(instanceId);
            return;
        }
        // Many instances share a dimension. Snapshot only this one's players before teleporting.
        var returning = level.players().stream()
                .filter(player -> DungeonManager.findInstanceAt(level, player.blockPosition())
                        .filter(found -> found.uuid().equals(instanceId)).isPresent())
                .toList();
        for (ServerPlayer player : returning) {
            beforeReturn.accept(player);
            TeleportManager.returnDungeonPlayerToLastOverworldPosition(player);
        }
        DungeonEncounterManager.clearInstance(instanceId);
        registry.removeInstance(instanceId);
        if (level.players().isEmpty()) DungeonManager.requestDestruction(level);
    }
}
