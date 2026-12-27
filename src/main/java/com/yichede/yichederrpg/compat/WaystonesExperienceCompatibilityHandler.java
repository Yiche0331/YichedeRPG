package com.yichede.yichederrpg.compat;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class WaystonesExperienceCompatibilityHandler {
    private static final String WAYSTONES_MOD_ID = "waystones";

    private WaystonesExperienceCompatibilityHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onXpChange(PlayerXpEvent.XpChange event) {
        if (event.getAmount() >= 0 || !isWaystonesCost()) {
            return;
        }
        event.setAmount(0);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLevelChange(PlayerXpEvent.LevelChange event) {
        if (event.getLevels() >= 0 || !isWaystonesCost()) {
            return;
        }
        event.setLevels(0);
    }

    private static boolean isWaystonesCost() {
        if (!ModList.get().isLoaded(WAYSTONES_MOD_ID)) {
            return false;
        }

        for (StackTraceElement element : Thread.currentThread().getStackTrace()) {
            String className = element.getClassName();
            if (className.startsWith("com.yichede.yichederrpg.")) {
                continue;
            }
            String lowerName = className.toLowerCase(java.util.Locale.ROOT);
            if (lowerName.startsWith("net.blay09.mods.waystones")
                    || lowerName.contains(".waystones.")) {
                return true;
            }
        }
        return false;
    }
}
