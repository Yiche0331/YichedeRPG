package com.yichede.yichederrpg.lottery;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class MaiLotteryEventHandler {
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MaiLotteryManager.tick(event.getServer());
    }
}
