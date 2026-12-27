package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.blockentity.SpiritForgingAnvilBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.MenuProvider;
import net.minecraft.server.level.ServerLevel;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipRemoteMenuSession;

/** Both workshop pages must remain attached to the same, live workstation. */
public final class SpiritWorkshopAccess {
    public static final int FORGING = 0;
    public static final int TEMPERING = 1;

    private SpiritWorkshopAccess() {}

    public static boolean isValid(SpiritForgingAnvilBlockEntity source, Player player) {
        if (source == null || source.isRemoved() || source.getLevel() == null) return false;
        if (source.getLevel().getBlockEntity(source.getBlockPos()) != source) return false;
        if (source.getLevel() instanceof ServerLevel level) {
            SpiritWarshipEntity ship = SpiritWarshipEntity.findByShadowPosition(level, source.getBlockPos());
            if (ship != null) return WarshipRemoteMenuSession.isActiveFor(player, ship) && ship.canModify(player);
        }
        var pos = source.getBlockPos();
        return player.level() == source.getLevel()
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D
                && source.stillValid(player);
    }

    public static boolean openPage(SpiritForgingAnvilBlockEntity source, Player player, MenuProvider page) {
        if (!isValid(source, player)) return false;
        SpiritWarshipEntity ship = source.getLevel() instanceof ServerLevel level
                ? SpiritWarshipEntity.findByShadowPosition(level, source.getBlockPos()) : null;
        boolean opened = com.yichede.yichederrpg.platform.RpgMenuBridge.openResult(player, page).isPresent();
        // Opening a new menu closes the old one, whose Close event clears remote access.
        if (opened && ship != null) WarshipRemoteMenuSession.open(player, ship);
        return opened;
    }
}
