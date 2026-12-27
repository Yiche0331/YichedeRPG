package com.yichede.yichederrpg.job;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;


@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class ClassQuestEventHandler {

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        ClassQuestContainer oldContainer = RpgPlayerBridge.classQuests(event.getOriginal());
        ClassQuestContainer newContainer = RpgPlayerBridge.classQuests(event.getEntity());
        newContainer.copyFrom(oldContainer);
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ClassQuestManager.abortTraining(serverPlayer);
            ClassQuestManager.syncToClient(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ClassQuestManager.syncToClient(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            ClassQuestManager.abortTraining(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassQuestManager.abortTraining(player);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Mob mob && ClassQuestManager.isTrainingMob(mob)) {
            event.getDrops().clear();
        }
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Mob mob && ClassQuestManager.isTrainingMob(mob)) {
            event.setDroppedExperience(0);
        }
    }

    public static void recordActiveSkillUse(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            SpiritVeinMainQuestManager.recordActiveSkillUsed(serverPlayer);
        }
    }

}
