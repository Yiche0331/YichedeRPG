package com.yichede.yichederrpg.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Optional;

/** A caller can validate an existing remote session, never grant one or obtain the vehicle. */
public interface RemoteMenuAccess {
    static Optional<RemoteMenuAccess> current() {
        return RPGSystemAPI.getAPI(RemoteMenuAccess.class);
    }

    boolean manages(Level level);
    boolean matches(Player player, Level level, BlockPos pos);
    boolean changePage(Player player, BlockEntity source, MenuProvider page);
}
