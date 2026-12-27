package com.yichede.yichederrpg.client.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Shared drawing primitives for the parchment-style machine screens. */
public abstract class MachinePanelScreen<T extends AbstractContainerMenu> extends RpgContainerScreenBridge<T> {
    protected static final int PANEL = 0xFFBFAE86;
    protected static final int PANEL_DARK = 0xFF6B5A3B;
    protected static final int SLOT_BG = 0xFFCDBB8F;
    private final int panelSoft;

    protected MachinePanelScreen(T menu, Inventory inventory, Component title,
                                 int width, int height, int panelSoft) {
        super(menu, inventory, title, width, height);
        this.panelSoft = panelSoft;
    }

    protected final void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 13, panelSoft);
        graphics.fill(x, y, x + width, y + 1, 0xFFE8DBB9);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + height, 0xFFE8DBB9);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_DARK);
    }

    protected final void drawBar(GuiGraphics graphics, int x, int y, int width, int height, int filled, int color) {
        graphics.fill(x, y, x + width, y + height, 0xFF3E321F);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF1C1A15);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, color);
    }

    protected final void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    protected final void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, PANEL_DARK);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }

    protected final void drawPlayerInventorySlots(GuiGraphics graphics, int x, int y) {
        drawPlayerInventorySlots(graphics, x, y, 3);
    }

    protected final void drawPlayerInventorySlots(GuiGraphics graphics, int x, int y, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlot(graphics, x + column * 18, y + row * 18);
            }
        }
    }
}
