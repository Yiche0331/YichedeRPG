package com.yichede.yichederrpg.warship;

import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WarshipRemoteMenuSession {
    private static final Map<UUID, Session> ACTIVE = new ConcurrentHashMap<>();
    private static final long SESSION_TICKS = 20L * 60L * 30L;

    private WarshipRemoteMenuSession() {
    }

    public static void open(Player player, SpiritWarshipEntity ship) {
        ACTIVE.put(player.getUUID(), new Session(
                ship.getUUID(), player.level().getGameTime() + SESSION_TICKS));
    }

    public static boolean isActive(Player player) {
        Session session = ACTIVE.get(player.getUUID());
        if (session == null || player.level().getGameTime() > session.expiresAt()) {
            ACTIVE.remove(player.getUUID());
            return false;
        }
        if (player.level().getServer() == null) {
            return false;
        }
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            if (level.getEntity(session.shipId()) instanceof SpiritWarshipEntity ship) {
                if (ship.canModify(player) && ship.systemsReady() && player.level() == ship.level()
                        && ship.getBoundingBox().inflate(16).contains(player.position())) {
                    return true;
                }
                ACTIVE.remove(player.getUUID());
                return false;
            }
        }
        ACTIVE.remove(player.getUUID());
        return false;
    }

    public static boolean isActiveFor(Player player, SpiritWarshipEntity ship) {
        Session session = ACTIVE.get(player.getUUID());
        return session != null && session.shipId().equals(ship.getUUID()) && isActive(player);
    }

    public static void close(Player player) {
        ACTIVE.remove(player.getUUID());
    }

    public static boolean matches(Player player, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        if (!(level instanceof ServerLevel shadow)) return false;
        SpiritWarshipEntity ship = SpiritWarshipEntity.findByShadowPosition(shadow, pos);
        return ship != null && ship.containsShadowBlock(pos) && isActiveFor(player, ship);
    }

    private record Session(UUID shipId, long expiresAt) {
    }
}
