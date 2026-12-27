package com.yichede.yichederrpg.firearm;

import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FirearmServerState {
    private static final Map<UUID, Boolean> AIMING = new HashMap<>();
    private static final Map<UUID, Long> NEXT_SHOT_TICK = new HashMap<>();
    private static final Map<UUID, Integer> OVERCHARGED_SHOTS = new HashMap<>();
    private static final Map<UUID, Integer> OVERCHARGED_LEVEL = new HashMap<>();
    private static final Map<UUID, ReloadState> RELOADING = new HashMap<>();
    private static final Map<UUID, BufferedShot> BUFFERED_SHOTS = new HashMap<>();

    public static void bufferShot(ServerPlayer player, ItemStack stack, long now) {
        long ready = NEXT_SHOT_TICK.getOrDefault(player.getUUID(), 0L);
        if (FirearmCombatRules.canBuffer(now, ready)) {
            BUFFERED_SHOTS.putIfAbsent(player.getUUID(), new BufferedShot(stack,
                    player.getInventory().getSelectedSlot(), player.level(), ready));
        }
    }

    public static void cancelBufferedShot(Player player) {
        BUFFERED_SHOTS.remove(player.getUUID());
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BufferedShot shot = BUFFERED_SHOTS.get(player.getUUID());
        if (shot == null) return;
        if (player.level() != shot.level || player.getMainHandItem() != shot.stack
                || player.getInventory().getSelectedSlot() != shot.slot || !player.isAlive()
                || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || RELOADING.containsKey(player.getUUID())) {
            cancelBufferedShot(player);
            return;
        }
        if (player.level().getGameTime() >= shot.ready) {
            cancelBufferedShot(player);
            FirearmUseHandler.shoot(player);
        }
    }

    public static void setAiming(Player player, boolean aiming) {
        if (player == null) {
            return;
        }
        if (aiming) {
            AIMING.put(player.getUUID(), true);
        } else {
            AIMING.remove(player.getUUID());
        }
    }

    public static boolean isAiming(Player player) {
        return player != null && AIMING.getOrDefault(player.getUUID(), false);
    }

    public static boolean isShotReady(Player player, long gameTime) {
        return player != null && gameTime >= NEXT_SHOT_TICK.getOrDefault(player.getUUID(), 0L);
    }

    public static void setNextShotTick(Player player, long nextTick) {
        if (player != null) {
            NEXT_SHOT_TICK.put(player.getUUID(), nextTick);
        }
    }

    public static void startReload(Player player, long finishTick, String firearmId) {
        if (player == null || firearmId == null || firearmId.isBlank()) {
            return;
        }
        RELOADING.put(player.getUUID(), new ReloadState(finishTick, firearmId));
        cancelBufferedShot(player);
    }

    public static boolean isReloading(Player player, long gameTime) {
        if (player == null) {
            return false;
        }
        ReloadState state = RELOADING.get(player.getUUID());
        if (state == null) {
            return false;
        }
        if (gameTime >= state.finishTick()) {
            return true;
        }
        return true;
    }

    public static boolean finishReload(Player player, long expectedFinishTick, String expectedFirearmId) {
        if (player == null) {
            return false;
        }
        UUID id = player.getUUID();
        ReloadState state = RELOADING.get(id);
        if (state == null || state.finishTick() != expectedFinishTick || !state.firearmId().equals(expectedFirearmId)) {
            return false;
        }
        RELOADING.remove(id);
        return true;
    }

    public static void cancelReload(Player player) {
        if (player != null) {
            RELOADING.remove(player.getUUID());
        }
    }

    public static void addOverchargedShot(Player player, int level) {
        addOverchargedShot(player, level, 1);
    }

    public static void addOverchargedShot(Player player, int level, int shots) {
        if (player == null) {
            return;
        }
        OVERCHARGED_SHOTS.put(player.getUUID(), Math.max(1, shots));
        OVERCHARGED_LEVEL.put(player.getUUID(), Math.max(1, level));
    }

    public static int consumeOverchargedLevel(Player player) {
        if (player == null) {
            return 0;
        }
        UUID id = player.getUUID();
        int shots = OVERCHARGED_SHOTS.getOrDefault(id, 0);
        if (shots <= 0) {
            return 0;
        }
        if (shots == 1) {
            OVERCHARGED_SHOTS.remove(id);
        } else {
            OVERCHARGED_SHOTS.put(id, shots - 1);
        }
        return Math.max(1, OVERCHARGED_LEVEL.getOrDefault(id, 1));
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        AIMING.remove(id);
        NEXT_SHOT_TICK.remove(id);
        OVERCHARGED_SHOTS.remove(id);
        OVERCHARGED_LEVEL.remove(id);
        RELOADING.remove(id);
        BUFFERED_SHOTS.remove(id);
    }

    private record BufferedShot(ItemStack stack, int slot, net.minecraft.world.level.Level level, long ready) {}

    private record ReloadState(long finishTick, String firearmId) {
    }
}
