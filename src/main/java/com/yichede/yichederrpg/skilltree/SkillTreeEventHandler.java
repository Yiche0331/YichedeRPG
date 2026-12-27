package com.yichede.yichederrpg.skilltree;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class SkillTreeEventHandler {
    private SkillTreeEventHandler() {
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        RpgPlayerBridge.skillTree(event.getEntity())
                .copyFrom(RpgPlayerBridge.skillTree(event.getOriginal()));
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillTreeManager.sync(player, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SkillTreeManager.sync(player, false);
        }
    }
}
