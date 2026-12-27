package com.yichede.yichederrpg.loot;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class LootFilterPickupHandler {
    private LootFilterPickupHandler() {
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (!LootFilterManager.shouldKeepForPlayer(player, event.getItemEntity().getItem())) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        LootFilterManager.copy(event.getOriginal(), event.getEntity());
    }
}
