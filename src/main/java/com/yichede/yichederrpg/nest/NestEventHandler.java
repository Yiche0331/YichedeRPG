package com.yichede.yichederrpg.nest;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class NestEventHandler {
    private NestEventHandler() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        NestEventManager.cleanupNestInstanceDimensionFolders(event.getServer(), "startup");
        NestEventManager.clear();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        NestEventManager.onServerStopping(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        NestEventManager.cleanupNestInstanceDimensionFolders(event.getServer(), "shutdown");
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        NestEventManager.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        NestEventManager.onMobDeath(mob, extractServerPlayer(event.getSource()));
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Mob mob && NestEventManager.isNestEventMob(mob)) {
            event.getDrops().clear();
        }
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Mob mob && NestEventManager.isNestEventMob(mob)) {
            event.setDroppedExperience(0);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NestEventManager.onPlayerLogin(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NestEventManager.onPlayerLogout(player);
        }
    }

    private static ServerPlayer extractServerPlayer(DamageSource source) {
        Player player = extractPlayer(source.getEntity());
        if (player == null) {
            player = extractPlayer(source.getDirectEntity());
        }
        return player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }

    private static Player extractPlayer(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof Projectile projectile) {
            return extractPlayer(projectile.getOwner());
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player owner) {
            return owner;
        }
        return null;
    }
}
