package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;

public class DimensionEventHandler {
    private static final int HUB_STATE_ENFORCE_INTERVAL_TICKS = 20 * 5;

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        HubIslandGenerator.onServerAboutToStart();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        HubIslandGenerator.tickPreload(event.getServer());
    }

    @SubscribeEvent
    public static void onPlayerChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (event.getFrom() == Level.OVERWORLD) {
                TeleportManager.saveLastOverworldPosition(player);
            }

            if (event.getTo() == ModDimensions.RPG_HUB_LEVEL || event.getTo() == ModDimensions.RPG_HUB_MIRROR_LEVEL) {
                YiCheDeRPG.LOGGER.info("Player {} entered {}", player.getName().getString(),
                        event.getTo().identifier());
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == Level.OVERWORLD) {
            TeleportManager.saveOverworldDeathReturnPosition(player);
        }
    }

    @SubscribeEvent
    public static void onHubLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !ModDimensions.isRPGHubLike(level)) {
            return;
        }
        if (level.getGameTime() % HUB_STATE_ENFORCE_INTERVAL_TICKS != 0L) {
            return;
        }

        enforceClearHubWeather(level);
        discardUntrackedHubMobs(level);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()
                || !(event.getOriginal() instanceof ServerPlayer original)
                || !(event.getEntity() instanceof ServerPlayer revived)) {
            return;
        }

        TeleportManager.copyTeleportDataAfterDeath(original, revived);
    }

    private static void enforceClearHubWeather(ServerLevel level) {
        var weather = level.getWeatherData();
        weather.setClearWeatherTime(6000);
        weather.setRainTime(0);
        weather.setThunderTime(0);
        weather.setRaining(false);
        weather.setThundering(false);
    }

    private static void discardUntrackedHubMobs(ServerLevel level) {
        List<Mob> mobsToDiscard = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob mob && shouldDiscardUntrackedHubMob(mob)) {
                mobsToDiscard.add(mob);
            }
        }
        mobsToDiscard.forEach(Mob::discard);
    }

    private static boolean shouldDiscardUntrackedHubMob(Mob mob) {
        if (mob.isPersistenceRequired()) {
            return false;
        }
        if (mob.getType().getCategory() != MobCategory.MONSTER) {
            return false;
        }
        if (mob.getPersistentData().contains("yichederrpg:npc_type")
                || mob.getPersistentData().contains("yichederrpg:class_training_mob")
                || mob.getPersistentData().contains("yichederrpg:rift_guardian")
                || mob.getPersistentData().contains("yichederrpg:nest_event_mob")
                || mob.getPersistentData().contains("yichederrpg:nest_arena_mob")) {
            return false;
        }
        return true;
    }
}
