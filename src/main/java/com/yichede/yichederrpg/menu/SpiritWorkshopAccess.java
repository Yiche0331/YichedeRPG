package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.api.RemoteMenuAccess;
import com.yichede.yichederrpg.blockentity.SpiritForgingAnvilBlockEntity;
import com.yichede.yichederrpg.platform.RpgMenuBridge;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.MenuProvider;

/** Both workshop pages must remain attached to the same, live workstation. */
public final class SpiritWorkshopAccess {
    public static final int FORGING = 0;
    public static final int TEMPERING = 1;

    private SpiritWorkshopAccess() {}

    public static boolean isValid(SpiritForgingAnvilBlockEntity source, Player player) {
        if (source == null || source.isRemoved() || source.getLevel() == null) return false;
        if (source.getLevel().getBlockEntity(source.getBlockPos()) != source) return false;
        var remote = RemoteMenuAccess.current().orElse(null);
        if (remote != null && remote.manages(source.getLevel()))
            return remote.matches(player, source.getLevel(), source.getBlockPos());
        var pos = source.getBlockPos();
        return player.level() == source.getLevel()
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D
                && source.stillValid(player);
    }

    public static boolean openPage(SpiritForgingAnvilBlockEntity source, Player player, MenuProvider page) {
        if (!isValid(source, player)) return false;
        var remote = RemoteMenuAccess.current().orElse(null);
        if (remote != null && remote.manages(source.getLevel()))
            return remote.changePage(player, source, page);
        return RpgMenuBridge.openResult(player, page).isPresent();
    }
}
