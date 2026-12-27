package com.yichede.yichederrpg.teleport;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class PsynergyTeleportEventHandler {
    private PsynergyTeleportEventHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        PsynergyTeleportManager.tickNaturalGeneration(event.getServer());
        PsynergyTeleportManager.tickBrokenRepairHints(event.getServer());
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        PsynergyTeleportManager.forgetPlayer(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        PsynergyTeleportManager.clearTransientState();
    }
}
