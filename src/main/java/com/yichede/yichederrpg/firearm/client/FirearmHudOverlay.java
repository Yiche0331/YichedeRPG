package com.yichede.yichederrpg.firearm.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.firearm.registry.FirearmDataComponents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class FirearmHudOverlay {
    public static final Identifier FIREARM_AIM_LAYER =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "firearm_aim");
    private static final int RELOAD_BAR_WIDTH = 78;
    private static final int RELOAD_BAR_HEIGHT = 5;

    private FirearmHudOverlay() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        render(new GuiGraphics(graphics), graphics.deltaTracker());
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || !mc.options.getCameraType().isFirstPerson() || com.yichede.yichederrpg.client.RpgClientBridge.hideGui() || com.yichede.yichederrpg.client.RpgClientBridge.hasScreen()) {
            return;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(mc.player);
        if (weapon.isEmpty() || !(weapon.getItem() instanceof FirearmItem firearm)) {
            FirearmClientState.setAiming(false);
            FirearmClientState.clearReloadProgress();
            return;
        }

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        int centerX = width / 2;
        int centerY = height / 2;
        boolean aiming = FirearmClientState.isAiming();
        float degrees = com.yichede.yichederrpg.firearm.skill.SpiritGunnerSkillHooks.previewSpread(mc.player, firearm.spread(aiming));
        if (firearm.pelletCount() > 1) degrees *= firearm.pelletSpreadMultiplier();
        int gap = Math.min(height / 3, com.yichede.yichederrpg.firearm.FirearmBallistics.reticleRadius(
                degrees, mc.gameRenderer.mainCamera().getFov(), height));
        int arm = aiming ? 9 : 6;
        int color = aiming ? 0xFF8FFFF0 : 0xFFE8F7FF;

        if (aiming && firearm.aimFovMultiplier() <= 0.45F) {
            graphics.fill(0, 0, width, height, 0x22000000);
            drawScopeCorners(graphics, centerX, centerY, 48, 0x8877FFF2);
        }

        // Center is the zeroed sight line; the outer arms show the actual angular cone.
        graphics.fill(centerX - 1, centerY - 1, centerX + 1, centerY + 1, color);
        if (firearm.pelletCount() > 1) drawScopeCorners(graphics, centerX, centerY, gap, color);
        if (firearm.explosionRadius() > 0) {
            // A chevron distinguishes explosive weapons; not a fake distance/drop scale.
            for (int pixel = 0; pixel < 5; pixel++) {
                graphics.fill(centerX - 4 + pixel, centerY + 12 + pixel, centerX - 3 + pixel, centerY + 13 + pixel, 0xFFCCBB77);
                graphics.fill(centerX + 4 - pixel, centerY + 12 + pixel, centerX + 5 - pixel, centerY + 13 + pixel, 0xFFCCBB77);
            }
        }
        graphics.fill(centerX - 1, centerY - gap - arm, centerX + 1, centerY - gap, color);
        graphics.fill(centerX - 1, centerY + gap, centerX + 1, centerY + gap + arm, color);
        graphics.fill(centerX - gap - arm, centerY - 1, centerX - gap, centerY + 1, color);
        graphics.fill(centerX + gap, centerY - 1, centerX + gap + arm, centerY + 1, color);

        int loaded = weapon.getOrDefault(FirearmDataComponents.LOADED_AMMO.get(), 0);
        Component ammo = Component.translatable("hud.yichederrpg.firearm.ammo", loaded, firearm.magazineSize());
        graphics.drawString(mc.font, ammo, centerX + 14, centerY + Math.max(16, gap + 12),
                loaded > 0 ? 0xFFBFFFEA : 0xFFFF7777, false);

        if (FirearmClientState.isReloading()) {
            float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
            drawReloadBar(graphics, mc, centerX, centerY + Math.max(40, gap + 36), FirearmClientState.reloadProgress(partialTick));
        }
    }

    private static void drawReloadBar(GuiGraphics graphics, Minecraft mc, int centerX, int y, float progress) {
        int x = centerX - RELOAD_BAR_WIDTH / 2;
        int fill = Math.min(RELOAD_BAR_WIDTH, Math.max(0, Math.round(RELOAD_BAR_WIDTH * progress)));
        int border = progress >= 0.995F ? 0xFFB8FFF6 : 0xFF62E6E4;

        graphics.fill(x - 2, y - 2, x + RELOAD_BAR_WIDTH + 2, y + RELOAD_BAR_HEIGHT + 2, 0x99000000);
        graphics.fill(x, y, x + RELOAD_BAR_WIDTH, y + RELOAD_BAR_HEIGHT, 0xCC122128);
        graphics.fill(x, y, x + fill, y + RELOAD_BAR_HEIGHT, 0xFF55E6E0);
        graphics.fill(x, y, x + Math.min(fill, 2), y + RELOAD_BAR_HEIGHT, 0xFFEFFFFF);
        drawOutline(graphics, x - 1, y - 1, RELOAD_BAR_WIDTH + 2, RELOAD_BAR_HEIGHT + 2, border);

        Component label = Component.translatable("hud.yichederrpg.firearm.reloading");
        graphics.drawString(mc.font, label, centerX - mc.font.width(label) / 2, y - 11, 0xFFB8FFF6, false);
    }

    private static void drawScopeCorners(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        int len = 12;
        graphics.fill(centerX - radius, centerY - radius, centerX - radius + len, centerY - radius + 1, color);
        graphics.fill(centerX - radius, centerY - radius, centerX - radius + 1, centerY - radius + len, color);
        graphics.fill(centerX + radius - len, centerY - radius, centerX + radius, centerY - radius + 1, color);
        graphics.fill(centerX + radius - 1, centerY - radius, centerX + radius, centerY - radius + len, color);
        graphics.fill(centerX - radius, centerY + radius - 1, centerX - radius + len, centerY + radius, color);
        graphics.fill(centerX - radius, centerY + radius - len, centerX - radius + 1, centerY + radius, color);
        graphics.fill(centerX + radius - len, centerY + radius - 1, centerX + radius, centerY + radius, color);
        graphics.fill(centerX + radius - 1, centerY + radius - len, centerX + radius, centerY + radius, color);
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }
}
