package com.yichede.yichederrpg.client.render;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public class MobHealthRenderer {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        // 已改為 MobTargetOverlay（GUI Layer）顯示，避免 ActionBar 方案刷屏與難看。
        // 保留此類避免破壞相依，但不再輸出 ActionBar 訊息。
        return;
    }
}
