package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class VirtualBowInteractionHandler {
    private VirtualBowInteractionHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!shouldReserveRightClickForVirtualBow(event.getEntity())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!shouldReserveRightClickForVirtualBow(event.getEntity())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    private static boolean shouldReserveRightClickForVirtualBow(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (VirtualBowHandler.isCharging(serverPlayer) && !VirtualBowHandler.canUseWeaponSlotBow(serverPlayer)) {
            VirtualBowHandler.cancel(serverPlayer);
        }
        return VirtualBowHandler.isCharging(serverPlayer)
                || VirtualKineticWeaponHandler.isUsing(serverPlayer);
    }
}
