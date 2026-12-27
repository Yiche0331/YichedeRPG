package com.yichede.yichederrpg.client.playeranimation;

import net.minecraft.client.Minecraft;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class RpgPlayerAnimationClientData {
    private static final Map<UUID, ActiveAnimation> ACTIVE = new ConcurrentHashMap<>();

    private RpgPlayerAnimationClientData() {
    }

    public static void play(UUID playerId, String animationId, int durationTicks, int priority) {
        if (playerId == null || animationId == null || animationId.isBlank()) {
            return;
        }
        if (durationTicks <= 0) {
            clear(playerId, animationId);
            return;
        }

        long now = currentGameTime();
        ActiveAnimation existing = active(playerId);
        if (existing != null && existing.priority() > priority) {
            return;
        }
        ACTIVE.put(playerId, new ActiveAnimation(animationId, now, Math.max(1, durationTicks), priority));
    }

    public static ActiveAnimation active(UUID playerId) {
        if (playerId == null) {
            return null;
        }
        ActiveAnimation animation = ACTIVE.get(playerId);
        if (animation == null) {
            return null;
        }
        if (animation.isExpired(currentGameTime())) {
            ACTIVE.remove(playerId, animation);
            return null;
        }
        return animation;
    }

    public static boolean isWeaponSlotRenderActive(UUID playerId) {
        return active(playerId) != null;
    }

    public static void clear(UUID playerId, String animationId) {
        if (playerId == null || animationId == null) {
            return;
        }
        ACTIVE.computeIfPresent(playerId, (id, animation) ->
                animationId.equals(animation.animationId()) ? null : animation);
    }

    public static void clearAll() {
        ACTIVE.clear();
    }

    public static long currentGameTime() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0L : minecraft.level.getGameTime();
    }

    public record ActiveAnimation(String animationId, long startGameTime, int durationTicks, int priority) {
        public boolean isExpired(long now) {
            return now > startGameTime + durationTicks;
        }

        public float progress(long now) {
            if (durationTicks <= 0) {
                return 1.0F;
            }
            float progress = (now - startGameTime) / (float) durationTicks;
            return Math.max(0.0F, Math.min(1.0F, progress));
        }
    }
}
