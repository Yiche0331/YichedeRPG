package com.yichede.yichederrpg.party;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class PartyEventHandler {

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PartyService.reconcile(player);
        PartyMatchManager.deliverRefund(player);
        PartyService.sync(player);
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PartyMatchManager.disconnected(player);
            PartyService.clearSyncCache(player);
        }
    }

    @SubscribeEvent
    public void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        PartyMatchManager.stop(event.getServer());
    }

    @SubscribeEvent
    public void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        PartyService.clearSession();
    }

    @SubscribeEvent
    public void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        PartyMatchManager.tick(event.getServer());
        
        // Keep status traffic bounded; admission/cancellation also sync immediately.
        if (event.getServer().getTickCount() % 40 == 0) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                PartyService.syncIfChanged(player);
            }
        }
    }
}

