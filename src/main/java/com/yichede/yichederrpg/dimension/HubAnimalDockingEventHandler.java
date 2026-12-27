package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class HubAnimalDockingEventHandler {
    private HubAnimalDockingEventHandler() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        HubAnimalDockingManager.clearPending();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        HubAnimalDockingManager.clearPending();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        HubAnimalDockingManager.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onAnchorPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && ModDimensions.isRPGHub(level)
                && event.getPlacedBlock().is(ModBlocks.ANIMAL_DOCKING_ANCHOR.get())) {
            HubAnimalDockingSavedData.get(level.getServer()).addAnchor(event.getPos());
        }
    }

    @SubscribeEvent
    public static void onAnchorBroken(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && ModDimensions.isRPGHub(level)
                && event.getState().is(ModBlocks.ANIMAL_DOCKING_ANCHOR.get())) {
            HubAnimalDockingSavedData.get(level.getServer()).removeAnchor(event.getPos());
        }
    }
}
