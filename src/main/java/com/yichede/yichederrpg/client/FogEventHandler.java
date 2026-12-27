package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public class FogEventHandler {

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        FogType fogType = event.getType();
        // 檢查相機是否在水下或岩漿下
        if (fogType == FogType.WATER || fogType == FogType.LAVA) {
            // 設置霧氣開始距離（原本流體中很近就開始有霧）
            event.setNearPlaneDistance(-10.0F);
            // 設置霧氣結束距離（大幅增加以提升能見度）
            // 對於岩漿，原本的可視距離非常短（約 1-3 格），現在調整為 192.0F
            event.setFarPlaneDistance(192.0F);
        }
    }
}
