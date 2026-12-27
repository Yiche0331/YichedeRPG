package com.yichede.yichederrpg.client.gui;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryEffectHelper;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.client.VirtualBowChargeClient;
import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import com.yichede.yichederrpg.equipment.VirtualBowAmmoHelper;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

public final class VirtualBowChargeOverlay {
    public static final Identifier VIRTUAL_BOW_CHARGE_LAYER =
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "virtual_bow_charge");

    private static final int BAR_WIDTH = 76;
    private static final int BAR_HEIGHT = 6;

    private VirtualBowChargeOverlay() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        render(new GuiGraphics(graphics), graphics.deltaTracker());
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || com.yichede.yichederrpg.client.RpgClientBridge.hideGui() || com.yichede.yichederrpg.client.RpgClientBridge.hasScreen() || !VirtualBowChargeClient.isCharging()) {
            return;
        }

        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(mc.player);
        if (!VirtualBowAmmoHelper.isSupportedWeapon(weapon)) {
            VirtualBowChargeClient.stop();
            return;
        }

        int usedTicks = VirtualBowChargeClient.getUsedTicks(mc.player);
        float progress;
        if (weapon.getItem() instanceof CrossbowItem) {
            progress = Math.min(1.0F, usedTicks / (float) Math.max(1, CrossbowItem.getChargeDuration(weapon, mc.player)));
        } else {
            double bonus = BowDrawSpeedHelper.clampTotalPercent(AttributeClientData.get(AttributeTypes.BOW_DRAW_SPEED)
                    + AccessoryEffectHelper.getBowDrawSpeedBonusPercent(mc.player));
            progress = BowDrawSpeedHelper.pullProgress(usedTicks, bonus);
        }

        int x = mc.getWindow().getGuiScaledWidth() / 2 - BAR_WIDTH / 2;
        int y = mc.getWindow().getGuiScaledHeight() / 2 + 16;
        int fillWidth = Math.min(BAR_WIDTH, Math.max(0, Math.round(BAR_WIDTH * progress)));
        boolean full = progress >= 1.0F;
        int fillColor = full ? 0xFF70E860 : 0xFFE8B84A;

        graphics.fill(x - 2, y - 2, x + BAR_WIDTH + 2, y + BAR_HEIGHT + 2, 0xAA000000);
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xCC191919);
        graphics.fill(x, y, x + fillWidth, y + BAR_HEIGHT, fillColor);
        drawOutline(graphics, x - 1, y - 1, BAR_WIDTH + 2, BAR_HEIGHT + 2, full ? 0xFFB8FF9A : 0xFFFFD46A);

        Component label = full
                ? Component.translatable("hud.yichederrpg.virtual_bow.full")
                : Component.translatable("hud.yichederrpg.virtual_bow.charging");
        int labelWidth = mc.font.width(label);
        graphics.drawString(mc.font, label, x + (BAR_WIDTH - labelWidth) / 2, y - 11,
                full ? 0xFFB8FF9A : 0xFFFFD46A, false);
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }
}
