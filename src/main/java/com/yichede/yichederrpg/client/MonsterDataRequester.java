package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.monster.client.MonsterClientData;
import com.yichede.yichederrpg.network.packet.RequestMonsterDataPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public class MonsterDataRequester {

    private static int lastEntityId = -1;
    private static long lastRequestTick = 0;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        var level = mc.level;
        var conn = mc.getConnection();
        if (player == null || level == null || conn == null) {
            lastEntityId = -1;
            lastRequestTick = 0L;
            return;
        }
        Mob mob = null;
        if (mc.hitResult instanceof EntityHitResult ehr && ehr.getEntity() instanceof Mob m) {
            mob = m;
        }
        if (mob == null) {
            lastEntityId = -1;
            return;
        }
        int id = mob.getId();
        if (MonsterClientData.get(id) != null) {
            return;
        }

        long now = level.getGameTime();
        // 每個 entity 最多每 1 秒請求一次
        if (id == lastEntityId && now - lastRequestTick < 20) {
            return;
        }
        lastEntityId = id;
        lastRequestTick = now;
        RpgNetworkBridge.sendToServer(new RequestMonsterDataPacket(id));
    }
}







