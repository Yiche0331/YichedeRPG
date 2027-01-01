package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class DimensionEventHandler {
    private static final int HUB_STATE_ENFORCE_INTERVAL_TICKS = 20 * 5;

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        HubIslandGenerator.onServerAboutToStart();
    }

    /** Bind before chunk requests. Datapack dimension settings alone don't distinguish old worlds. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHubLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel hub) || !ModDimensions.isRPGHubLike(hub)
                || !(hub.getChunkSource().getGenerator() instanceof HubChunkGenerator generator)) return;
        var server = hub.getServer();
        var main = HubIslandSavedData.get(server);
        var mirror = RpgSavedDataBridge.overworld(server, HubIslandSavedData.MIRROR_TYPE);
        Path root = server.getWorldPath(LevelResource.ROOT);
        boolean reflected = ModDimensions.isRPGHubMirror(hub);
        var current = reflected ? mirror : main;
        var other = reflected ? main : mirror;
        boolean useLegacy = false;
        if (current.landscape().isEmpty()) {
            var peerKey = reflected ? ModDimensions.RPG_HUB_LEVEL : ModDimensions.RPG_HUB_MIRROR_LEVEL;
            boolean peerLegacy = other.landscape().map(court -> !court).orElseGet(() ->
                    Boolean.getBoolean("yichederrpg.hub.legacy")
                            || hasRegion(DimensionType.getStorageFolder(peerKey, root).resolve("region")));
            useLegacy = peerLegacy || hasRegion(DimensionType.getStorageFolder(hub.dimension(), root).resolve("region"));
        }
        generator.bindLandscape(current.selectLandscape(useLegacy), reflected);
    }

    private static boolean hasRegion(Path dir) {
        if (Files.notExists(dir)) return false;
        try (var files = Files.newDirectoryStream(dir, "*.mca")) {
            return files.iterator().hasNext();
        } catch (IOException | java.nio.file.DirectoryIteratorException ex) {
            YiCheDeRPG.LOGGER.warn("[RPG Hub] Cannot verify empty terrain, retaining legacy layout", ex);
            return true;
        }
    }

    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        HubIslandGenerator.onServerStopped();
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
