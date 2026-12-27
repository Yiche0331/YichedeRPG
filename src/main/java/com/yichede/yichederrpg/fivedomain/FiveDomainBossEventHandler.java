package com.yichede.yichederrpg.fivedomain;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class FiveDomainBossEventHandler {
    private FiveDomainBossEventHandler() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        FiveDomainBossManager.clear();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        FiveDomainBossManager.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        FiveDomainBossManager.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Mob mob && FiveDomainBossManager.isFiveDomainGuardian(mob)) {
            event.setDroppedExperience(0);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()
                || !(event.getOriginal() instanceof ServerPlayer original)
                || !(event.getEntity() instanceof ServerPlayer revived)) {
            return;
        }
        FiveDomainBossManager.copySavedReturnPoint(original, revived);
    }
}
