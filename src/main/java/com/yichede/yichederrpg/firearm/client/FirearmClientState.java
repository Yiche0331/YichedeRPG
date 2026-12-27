package com.yichede.yichederrpg.firearm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class FirearmClientState {
    private static boolean aiming;
    private static long reloadStartGameTime;
    private static int reloadTotalTicks;
    private static long lastShotGameTime = Long.MIN_VALUE;
    private static Object animationLevel;
    private static Object animationPlayer;
    private static Object animationItem;
    private static int animationSlot = -1;

    public static void reset() {
        aiming = false;
        clearReloadProgress();
        lastShotGameTime = Long.MIN_VALUE;
        animationLevel = null;
        animationPlayer = null;
        animationItem = null;
        animationSlot = -1;
    }

    /** Ammo updates may replace the stack; slot + item survive those updates, but not weapon swaps. */
    public static void validateHeldWeapon() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { reset(); return; }
        Object item = mc.player.getMainHandItem().getItem();
        int slot = mc.player.getInventory().getSelectedSlot();
        if (animationLevel != mc.level || animationPlayer != mc.player || animationItem != item || animationSlot != slot) {
            reset();
            animationLevel = mc.level;
            animationPlayer = mc.player;
            animationItem = item;
            animationSlot = slot;
        }
    }

    public static float shotAge(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || lastShotGameTime == Long.MIN_VALUE) return -1;
        long age = mc.level.getGameTime() - lastShotGameTime;
        return age < 0 || age > 5 ? -1 : age + partialTick;
    }

    private FirearmClientState() {
    }

    public static boolean isAiming() {
        return aiming;
    }

    public static void setAiming(boolean value) {
        aiming = value;
    }

    public static void setReloadProgress(int totalTicks) {
        validateHeldWeapon();
        if (totalTicks <= 0) {
            clearReloadProgress();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clearReloadProgress();
            return;
        }
        reloadStartGameTime = mc.level.getGameTime();
        reloadTotalTicks = totalTicks;
    }

    public static boolean isReloading() {
        return reloadTotalTicks > 0;
    }

    public static float reloadProgress(float partialTick) {
        if (reloadTotalTicks <= 0) {
            return 0.0F;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clearReloadProgress();
            return 0.0F;
        }
        float elapsed = mc.level.getGameTime() - reloadStartGameTime + partialTick;
        if (elapsed > reloadTotalTicks + 4.0F) {
            clearReloadProgress();
            return 0.0F;
        }
        return Math.clamp(elapsed / reloadTotalTicks, 0.0F, 1.0F);
    }

    public static void clearReloadProgress() {
        reloadStartGameTime = 0L;
        reloadTotalTicks = 0;
    }

    public static void applyRecoil(float pitch, float yaw) {
        validateHeldWeapon();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (mc.level != null) lastShotGameTime = mc.level.getGameTime();
        float control = aiming ? 0.62F : 1.0F;
        float yawOffset = (mc.player.getRandom().nextFloat() - 0.5F) * yaw * control;
        mc.player.setXRot(Math.clamp(mc.player.getXRot() - pitch * control, -90.0F, 90.0F));
        mc.player.setYRot(mc.player.getYRot() + yawOffset);
    }
}
