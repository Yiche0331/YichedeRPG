package com.yichede.yichederrpg.quest;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class TutorialQuestEventHandler {
    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TutorialQuestManager.ensureStarted(player);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            event.getEntity().getPersistentData().putInt("yichederrpg:tutorial_step",
                    event.getOriginal().getPersistentData().getIntOr("yichederrpg:tutorial_step", 0));
            event.getEntity().getPersistentData().putBoolean("yichederrpg:tutorial_done",
                    event.getOriginal().getPersistentData().getBooleanOr("yichederrpg:tutorial_done", false));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            TutorialQuestManager.tick(player);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            TutorialQuestManager.recordMonsterKill(player, event.getEntity());
        }
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TutorialQuestManager.tick(player);
        }
    }
}
