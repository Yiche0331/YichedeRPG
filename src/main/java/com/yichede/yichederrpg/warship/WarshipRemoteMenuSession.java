package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.api.RemoteMenuAccess;
import com.yichede.yichederrpg.platform.RpgMenuBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class WarshipRemoteMenuSession implements RemoteMenuAccess {
    private final Map<UUID, Session> active = new ConcurrentHashMap<>();
    private static final long SESSION_TICKS = 20L * 60L * 30L;

    void clear() {
        active.clear();
    }

    static WarshipRemoteMenuSession current() {
        return RemoteMenuAccess.current().orElse(null) instanceof WarshipRemoteMenuSession menus ? menus : null;
    }

    void open(Player player, SpiritWarshipEntity ship) {
        active.put(player.getUUID(), new Session(
                ship.getUUID(), player.level().getGameTime() + SESSION_TICKS));
    }

    private boolean isActiveFor(Player player, SpiritWarshipEntity ship) {
        Session session = active.get(player.getUUID());
        if (session == null || !session.shipId().equals(ship.getUUID())) return false;
        // The shadow owner is already known. Validate its live identity in the player's level only.
        if (player.level() instanceof ServerLevel level && player.level() == ship.level()
                && level.getGameTime() <= session.expiresAt() && level.getEntity(session.shipId()) == ship
                && ship.canModify(player) && ship.systemsReady()
                && ship.getBoundingBox().inflate(16).contains(player.position())) return true;
        active.remove(player.getUUID(), session);
        return false;
    }

    void close(Player player) {
        active.remove(player.getUUID());
    }

    @Override public boolean manages(Level level) {
        return level instanceof ServerLevel && level.dimension().equals(WarshipDimensions.MACHINE_SPACE);
    }

    @Override public boolean matches(Player player, Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel shadow) || !manages(shadow)) return false;
        SpiritWarshipEntity ship = SpiritWarshipEntity.findByShadowPosition(shadow, pos);
        return ship != null && ship.containsShadowBlock(pos) && isActiveFor(player, ship);
    }

    @Override public boolean changePage(Player player, BlockEntity source, MenuProvider page) {
        if (!(source.getLevel() instanceof ServerLevel shadow) || source.isRemoved()
                || shadow.getBlockEntity(source.getBlockPos()) != source) return false;
        var pos = source.getBlockPos();
        SpiritWarshipEntity ship = SpiritWarshipEntity.findByShadowPosition(shadow, pos);
        if (ship == null || !ship.containsShadowBlock(pos) || !isActiveFor(player, ship)) return false;
        // Opening a page closes the previous menu first. Only renew an authorized, successful switch.
        boolean opened = RpgMenuBridge.openResult(player, page).isPresent();
        if (opened) open(player, ship);
        return opened;
    }

    private record Session(UUID shipId, long expiresAt) {
    }
}
