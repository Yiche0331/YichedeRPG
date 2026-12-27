package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class WarshipMiningService {
    private static final Map<UUID, MiningSession> SESSIONS = new HashMap<>();
    private static final WarshipMiningTickGate TICK_GATE = new WarshipMiningTickGate();

    private WarshipMiningService() {
    }

    public static void continueMining(ServerPlayer player, SpiritWarshipEntity ship, BlockPos localPos) {
        long gameTime = player.level().getServer().getTickCount();
        if (!TICK_GATE.accept(player.getUUID(), gameTime)) return;
        cleanup(gameTime);
        if (!ship.canModify(player) || !localPos.equals(ship.traceLocalBlockPos(player))) {
            SESSIONS.remove(player.getUUID());
            return;
        }
        ServerLevel shadow = player.level().getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null || ship.shadowAnchor().equals(BlockPos.ZERO)) {
            return;
        }
        BlockPos shadowPos = ship.shadowAnchor().offset(localPos);
        BlockState state = shadow.getBlockState(shadowPos);
        if (state.isAir() || state.is(WarshipContent.CORE.get())) {
            SESSIONS.remove(player.getUUID());
            return;
        }

        MiningSession session = SESSIONS.get(player.getUUID());
        if (session == null || !session.shipId().equals(ship.getUUID()) || !session.localPos().equals(localPos)
                || gameTime < session.lastTick() || gameTime - session.lastTick() > 4L) {
            session = new MiningSession(ship.getUUID(), localPos.immutable(), 0.0F, gameTime);
        }
        float step = player.getAbilities().instabuild
                ? 1.0F
                : state.getDestroyProgress(player, shadow, shadowPos);
        if (step <= 0.0F) {
            SESSIONS.remove(player.getUUID());
            return;
        }
        float progress = session.progress() + step;
        if (progress >= 1.0F) {
            SESSIONS.remove(player.getUUID());
            ship.safeBreakBlock(player, localPos);
        } else {
            SESSIONS.put(player.getUUID(),
                    new MiningSession(ship.getUUID(), localPos.immutable(), progress, gameTime));
        }
    }

    public static void clearPlayer(UUID player) { SESSIONS.remove(player); TICK_GATE.forget(player); }
    public static void clearSession() { SESSIONS.clear(); TICK_GATE.clear(); }

    private static void cleanup(long gameTime) {
        Iterator<Map.Entry<UUID, MiningSession>> iterator = SESSIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            long lastTick = iterator.next().getValue().lastTick();
            if (gameTime < lastTick || gameTime - lastTick > 20L) {
                iterator.remove();
            }
        }
    }

    private record MiningSession(UUID shipId, BlockPos localPos, float progress, long lastTick) {
    }
}
