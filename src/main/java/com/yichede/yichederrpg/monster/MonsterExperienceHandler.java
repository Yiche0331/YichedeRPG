package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class MonsterExperienceHandler {

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }

        if (event.getEntity().getPersistentData().getBooleanOr("yichederrpg:silent_despawn", false)) {
            event.setDroppedExperience(0);
            return;
        }

        var monsterAPI = RPGSystemAPI.getMonsterAPI();
        if (monsterAPI.isEmpty()) {
            return;
        }

        var mob = event.getEntity();
        if (monsterAPI.get().isRPGMonster(mob)) {
            event.setDroppedExperience(0);
        }
    }
}
