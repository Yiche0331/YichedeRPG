package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import com.yichede.yichederrpg.menu.PsynergyTurretMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class PsynergyTurretScreen extends RpgContainerScreenBridge<PsynergyTurretMenu> {
    private static final int BG = 0xFF1D2731;
    private static final int PANEL = 0xFF2F4051;
    private static final int PANEL_SOFT = 0xFF496278;
    private static final int PANEL_DARK = 0xFF0D141B;
    private static final int SLOT_BG = 0xFF1A2631;
    private static final int TEXT = 0xFFE3F7FF;
    private static final int TEXT_MUTED = 0xFF9DC6D8;
    private static final int TEXT_AQUA = 0xFF63E6FF;
    private static final int TEXT_GOLD = 0xFFFFCF5A;
    private static final int PLAYER_INVENTORY_X = 8;
    private static final int PLAYER_INVENTORY_Y = 84;
    private static final int HOTBAR_Y = 142;

    public PsynergyTurretScreen(PsynergyTurretMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 176);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, BG);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFF86ECFF);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFF86ECFF);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, PANEL_DARK);

        drawPanel(graphics, x + 18, y + 22, 140, 50);
        drawSlot(graphics, x + 79, y + 33);
        drawBar(graphics, x + 48, y + 58, 80, 7, menu.energyWidth(78));
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1, 3);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        drawCentered(graphics, Component.literal("能源槽"), 88, 25, TEXT_AQUA);
        graphics.drawString(font, Component.literal("儲能"), 18, 59, TEXT_MUTED, false);
        graphics.drawString(font, Component.literal(menu.energy() + "/" + menu.maxEnergy()), 132, 59, TEXT_GOLD, false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 74, TEXT, false);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 13, PANEL_SOFT);
        graphics.fill(x, y, x + width, y + 1, 0xFF86ECFF);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + height, 0xFF86ECFF);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_DARK);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF89DFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, int height, int filled) {
        graphics.fill(x, y, x + width, y + height, PANEL_DARK);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF0A1016);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, 0xFF4BE7FF);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private void drawPlayerInventorySlots(GuiGraphics graphics, int x, int y, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlot(graphics, x + column * 18, y + row * 18);
            }
        }
    }
}
